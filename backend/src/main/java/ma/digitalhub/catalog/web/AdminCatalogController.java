package ma.digitalhub.catalog.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.digitalhub.catalog.ProductStatus;
import ma.digitalhub.catalog.dto.CategoryDto;
import ma.digitalhub.catalog.dto.ProductSummaryDto;
import ma.digitalhub.catalog.dto.RejectRequest;
import ma.digitalhub.catalog.service.CategoryService;
import ma.digitalhub.catalog.service.ModerationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminCatalogController {

    private final ModerationService moderation;
    private final CategoryService categories;

    @GetMapping("/products")
    public Page<ProductSummaryDto> moderationQueue(
            @RequestParam(name = "status", defaultValue = "PENDING_REVIEW") ProductStatus status,
            @PageableDefault(size = 20) Pageable pageable) {
        return moderation.queue(status, pageable);
    }

    @PostMapping("/products/{id}/approve")
    public ResponseEntity<ProductSummaryDto> approve(@PathVariable UUID id) {
        return ResponseEntity.ok(moderation.approve(id));
    }

    @PostMapping("/products/{id}/reject")
    public ResponseEntity<ProductSummaryDto> reject(@PathVariable UUID id,
                                                    @Valid @RequestBody RejectRequest request) {
        return ResponseEntity.ok(moderation.reject(id, request.reason()));
    }

    @PostMapping("/categories")
    public ResponseEntity<CategoryDto> createCategory(
            @RequestParam String slug,
            @RequestParam String name,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) BigDecimal commissionRatePct,
            @RequestParam(defaultValue = "99") int position) {
        return ResponseEntity.status(201)
                .body(categories.create(slug, name, description, commissionRatePct, position));
    }
}
