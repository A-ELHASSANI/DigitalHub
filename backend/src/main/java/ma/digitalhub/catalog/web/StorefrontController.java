package ma.digitalhub.catalog.web;

import lombok.RequiredArgsConstructor;
import ma.digitalhub.catalog.dto.ProductSummaryDto;
import ma.digitalhub.catalog.service.ProductService;
import ma.digitalhub.seller.Store;
import ma.digitalhub.seller.repo.StoreRepository;
import ma.digitalhub.shared.error.NotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/stores")
@RequiredArgsConstructor
public class StorefrontController {

    private final ProductService productService;
    private final StoreRepository stores;

    @GetMapping("/{slug}")
    public Map<String, Object> storeInfo(@PathVariable String slug) {
        Store store = stores.findBySlugIgnoreCase(slug)
                .filter(s -> s.getStatus() == ma.digitalhub.seller.StoreStatus.ACTIVE)
                .orElseThrow(() -> NotFoundException.of("store", slug));
        return Map.of(
                "id", store.getId(),
                "name", store.getName(),
                "slug", store.getSlug(),
                "tagline", store.getTagline() == null ? "" : store.getTagline(),
                "description", store.getDescription() == null ? "" : store.getDescription(),
                "createdAt", store.getCreatedAt());
    }

    @GetMapping("/{slug}/products")
    public Page<ProductSummaryDto> storeProducts(@PathVariable String slug,
                                                 @RequestParam(name = "page", defaultValue = "0") int page,
                                                 @RequestParam(name = "size", defaultValue = "12") int size) {
        return productService.storeFront(slug, page, size);
    }
}
