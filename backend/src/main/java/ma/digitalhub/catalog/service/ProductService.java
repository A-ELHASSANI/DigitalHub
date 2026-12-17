package ma.digitalhub.catalog.service;

import lombok.RequiredArgsConstructor;
import ma.digitalhub.catalog.DeliveryType;
import ma.digitalhub.catalog.DigitalAsset;
import ma.digitalhub.catalog.Product;
import ma.digitalhub.catalog.ProductStatus;
import ma.digitalhub.catalog.dto.ProductCreateRequest;
import ma.digitalhub.catalog.dto.ProductDetailDto;
import ma.digitalhub.catalog.dto.ProductSummaryDto;
import ma.digitalhub.catalog.repo.DigitalAssetRepository;
import ma.digitalhub.catalog.repo.ProductRepository;
import ma.digitalhub.licensing.service.LicenseInventoryService;
import ma.digitalhub.seller.SellerProfile;
import ma.digitalhub.seller.repo.StoreRepository;
import ma.digitalhub.shared.config.SellerProperties;
import ma.digitalhub.shared.error.BusinessException;
import ma.digitalhub.shared.error.ConflictException;
import ma.digitalhub.shared.error.NotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Catalog: public search + seller CRUD + submit-for-review. All seller
 * operations verify ownership through the store→sellerProfile chain. License
 * stock questions are delegated to the licensing module (module boundary).
 */
@Service
@RequiredArgsConstructor
public class ProductService {

    private static final Pattern NON_ASCII = Pattern.compile("[^a-z0-9]+");
    private static final List<String> ALLOWED_SORTS = List.of("NEWEST", "PRICE_ASC", "PRICE_DESC");

    private final ProductRepository products;
    private final StoreRepository stores;
    private final DigitalAssetRepository assets;
    private final LicenseInventoryService licenseInventory;
    private final CategoryService categoryService;
    private final SellerProperties sellerProperties;

    // ---------- public ----------

    public Page<ProductSummaryDto> search(String categorySlug, String q,
                                          BigDecimal minPrice, BigDecimal maxPrice,
                                          String sort, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), clampSize(size), toSort(sort));
        return products.search(ProductStatus.ACTIVE, normalize(categorySlug), normalize(q),
                        minPrice, maxPrice, pageable)
                .map(ProductSummaryDto::from);
    }

    public ProductDetailDto publicDetail(UUID productId) {
        Product product = requireActiveProduct(productId);
        return toDetail(product);
    }

    /** Used by the cart module (module boundary: service call, not repo). */
    public Product requireActiveProduct(UUID productId) {
        return products.findById(productId)
                .filter(p -> p.getStatus() == ProductStatus.ACTIVE)
                .orElseThrow(() -> NotFoundException.of("product", productId));
    }

    public Page<ProductSummaryDto> storeFront(String storeSlug, int page, int size) {
        return products
                .findByStoreSlugIgnoreCaseAndStatus(storeSlug, ProductStatus.ACTIVE,
                        PageRequest.of(Math.max(0, page), clampSize(size),
                                Sort.by(Sort.Direction.DESC, "createdAt")))
                .map(ProductSummaryDto::from);
    }

    // ---------- seller ----------

    public Page<ProductSummaryDto> sellerProducts(UUID sellerProfileId, int page, int size) {
        return products
                .findByStoreSellerProfileIdOrderByCreatedAtDesc(sellerProfileId,
                        PageRequest.of(Math.max(0, page), clampSize(size)))
                .map(ProductSummaryDto::from);
    }

    @Transactional
    public ProductSummaryDto create(SellerProfile profile, ProductCreateRequest request) {
        var store = request.storeId() != null
                ? stores.findByIdAndSellerProfileId(request.storeId(), profile.getId())
                    .orElseThrow(() -> NotFoundException.of("store", request.storeId()))
                : stores.findBySellerProfileIdOrderByCreatedAtDesc(profile.getId()).stream()
                    .findFirst()
                    .orElseThrow(() -> new BusinessException(HttpStatus.CONFLICT, "NO_STORE",
                            "Create your store first via POST /api/v1/seller/stores"));

        int limit = sellerProperties.productLimitFor(profile.getSubscriptionPlan().name());
        long published = products.countByStoreSellerProfileIdAndStatusIn(profile.getId(),
                List.of(ProductStatus.DRAFT, ProductStatus.PENDING_REVIEW,
                        ProductStatus.ACTIVE, ProductStatus.REJECTED));
        if (published >= limit) {
            throw new ConflictException("PLAN_LIMIT_REACHED",
                    "Your " + profile.getSubscriptionPlan() + " plan allows " + limit
                            + " products — upgrade to list more");
        }

        Product product = new Product();
        product.setStore(store);
        product.setCategory(categoryService.requireById(request.categoryId()));
        product.setTitle(request.title().trim());
        product.setSlug(uniqueSlug(request.title()));
        product.setSummary(request.summary());
        product.setDescription(request.description());
        product.setPriceAmount(request.priceAmount().setScale(2, RoundingMode.HALF_UP));
        product.setCurrency(request.currency() == null ? "MAD" : request.currency());
        product.setDeliveryType(DeliveryType.valueOf(request.deliveryType().name()));
        product.setStatus(ProductStatus.DRAFT);
        return ProductSummaryDto.from(products.save(product));
    }

    @Transactional
    public ProductSummaryDto update(UUID sellerProfileId, UUID productId,
                                    ma.digitalhub.catalog.dto.ProductUpdateRequest request) {
        Product product = requireOwned(sellerProfileId, productId);
        if (request.title() != null) product.setTitle(request.title().trim());
        if (request.categoryId() != null) {
            product.setCategory(categoryService.requireById(request.categoryId()));
        }
        if (request.priceAmount() != null) {
            product.setPriceAmount(request.priceAmount().setScale(2, RoundingMode.HALF_UP));
        }
        if (request.summary() != null) product.setSummary(request.summary());
        if (request.description() != null) product.setDescription(request.description());
        // edits to a non-draft product always go back through moderation
        if (product.getStatus() != ProductStatus.DRAFT) {
            product.setStatus(ProductStatus.PENDING_REVIEW);
            product.setRejectionReason(null);
        }
        return ProductSummaryDto.from(products.save(product));
    }

    /** Submit for review: FILE products need a deliverable, LICENSE_KEY products need stock. */
    @Transactional
    public ProductSummaryDto submit(UUID sellerProfileId, UUID productId) {
        Product product = requireOwned(sellerProfileId, productId);
        if (product.getStatus() == ProductStatus.PENDING_REVIEW) {
            throw new ConflictException("ALREADY_SUBMITTED", "Product is already awaiting review");
        }
        if (product.getStatus() != ProductStatus.DRAFT && product.getStatus() != ProductStatus.REJECTED) {
            throw new ConflictException("NOT_SUBMITTABLE", "Product status does not allow submission");
        }
        validateReady(product);
        product.setStatus(ProductStatus.PENDING_REVIEW);
        product.setRejectionReason(null);
        return ProductSummaryDto.from(products.save(product));
    }

    public ProductDetailDto sellerDetail(UUID sellerProfileId, UUID productId) {
        return toDetail(requireOwned(sellerProfileId, productId));
    }

    public Product requireOwned(UUID sellerProfileId, UUID productId) {
        return products.findByIdAndStoreSellerProfileId(productId, sellerProfileId)
                .orElseThrow(() -> NotFoundException.of("product", productId));
    }

    public void validateReady(Product product) {
        if (product.getDeliveryType() == DeliveryType.LICENSE_KEY
                && licenseInventory.countAvailable(product.getId()) < 1) {
            throw new ConflictException("NO_LICENSE_STOCK",
                    "Import at least one license key before submitting this product");
        }
        if (product.getDeliveryType() == DeliveryType.FILE
                && !assets.existsByProductIdAndAssetType(product.getId(), DigitalAsset.AssetType.DELIVERABLE)) {
            throw new ConflictException("NO_DELIVERABLE_FILE",
                    "Upload the deliverable file before submitting this product");
        }
    }

    // ---------- helpers ----------

    private ProductDetailDto toDetail(Product product) {
        long stock = product.getDeliveryType() == DeliveryType.LICENSE_KEY
                ? licenseInventory.countAvailable(product.getId())
                : 0L;
        boolean hasFile = assets.existsByProductIdAndAssetType(
                product.getId(), DigitalAsset.AssetType.DELIVERABLE);
        return new ProductDetailDto(
                product.getId(),
                product.getTitle(),
                product.getSlug(),
                product.getSummary(),
                product.getDescription(),
                product.getPriceAmount(),
                product.getCurrency(),
                product.getDeliveryType(),
                product.getCategory().getSlug(),
                product.getCategory().getName(),
                product.getStore().getName(),
                product.getStore().getSlug(),
                product.getStore().getTagline(),
                ProductSummaryDto.ProductStatusDto.valueOf(product.getStatus().name()),
                product.getRejectionReason(),
                stock,
                hasFile,
                product.getCreatedAt());
    }

    private Sort toSort(String sort) {
        String safe = sort == null ? "NEWEST" : sort.toUpperCase(Locale.ROOT);
        if (!ALLOWED_SORTS.contains(safe)) {
            safe = "NEWEST";
        }
        return switch (safe) {
            case "PRICE_ASC" -> Sort.by(Sort.Direction.ASC, "priceAmount");
            case "PRICE_DESC" -> Sort.by(Sort.Direction.DESC, "priceAmount");
            default -> Sort.by(Sort.Direction.DESC, "createdAt");
        };
    }

    private int clampSize(int size) {
        return Math.min(Math.max(1, size), 50);
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String uniqueSlug(String title) {
        String base = slugify(title);
        return base + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    static String slugify(String input) {
        String normalized = Normalizer.normalize(input.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        String slug = NON_ASCII.matcher(normalized).replaceAll("-").replaceAll("(^-+|-+$)", "");
        return slug.isBlank() ? "product" : slug.substring(0, Math.min(slug.length(), 120));
    }
}
