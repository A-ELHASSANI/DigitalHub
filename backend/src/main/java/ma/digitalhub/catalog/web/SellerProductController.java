package ma.digitalhub.catalog.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.digitalhub.catalog.dto.ProductCreateRequest;
import ma.digitalhub.catalog.dto.ProductDetailDto;
import ma.digitalhub.catalog.dto.ProductSummaryDto;
import ma.digitalhub.catalog.dto.ProductUpdateRequest;
import ma.digitalhub.catalog.service.ProductService;
import ma.digitalhub.shared.security.AuthHelper;
import ma.digitalhub.seller.SellerProfile;
import ma.digitalhub.seller.service.SellerService;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Seller catalog management (requires ROLE_SELLER — see SecurityConfig). */
@RestController
@RequestMapping("/api/v1/seller/products")
@RequiredArgsConstructor
public class SellerProductController {

    private final ProductService productService;
    private final SellerService sellerService;

    @GetMapping
    public Page<ProductSummaryDto> myProducts(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        return productService.sellerProducts(currentSellerProfile().getId(), page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductSummaryDto create(@Valid @RequestBody ProductCreateRequest request) {
        return productService.create(currentSellerProfile(), request);
    }

    @GetMapping("/{id}")
    public ProductDetailDto detail(@PathVariable UUID id) {
        return productService.sellerDetail(currentSellerProfile().getId(), id);
    }

    @PatchMapping("/{id}")
    public ProductSummaryDto update(@PathVariable UUID id,
                                    @Valid @RequestBody ProductUpdateRequest request) {
        return productService.update(currentSellerProfile().getId(), id, request);
    }

    @PostMapping("/{id}/submit")
    public ProductSummaryDto submit(@PathVariable UUID id) {
        return productService.submit(currentSellerProfile().getId(), id);
    }

    private SellerProfile currentSellerProfile() {
        return sellerService.requireProfileOf(AuthHelper.requireCurrent().userId());
    }
}
