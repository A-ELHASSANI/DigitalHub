package ma.digitalhub.catalog.service;

import lombok.RequiredArgsConstructor;
import ma.digitalhub.catalog.Product;
import ma.digitalhub.catalog.ProductStatus;
import ma.digitalhub.catalog.repo.ProductRepository;
import ma.digitalhub.catalog.dto.ProductSummaryDto;
import ma.digitalhub.shared.error.ConflictException;
import ma.digitalhub.shared.error.NotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Admin moderation: approval makes a product publicly visible; rejection is
 * always motivated so the seller can fix and resubmit.
 */
@Service
@RequiredArgsConstructor
public class ModerationService {

    private final ProductRepository products;

    public Page<ProductSummaryDto> queue(ProductStatus status, Pageable pageable) {
        return products.findByStatus(status, pageable).map(ProductSummaryDto::from);
    }

    @Transactional
    public ProductSummaryDto approve(UUID productId) {
        Product product = require(productId);
        if (product.getStatus() != ProductStatus.PENDING_REVIEW) {
            throw new ConflictException("NOT_PENDING_REVIEW", "Only submitted products can be approved");
        }
        product.setStatus(ProductStatus.ACTIVE);
        return ProductSummaryDto.from(products.save(product));
    }

    @Transactional
    public ProductSummaryDto reject(UUID productId, String reason) {
        Product product = require(productId);
        if (product.getStatus() != ProductStatus.PENDING_REVIEW) {
            throw new ConflictException("NOT_PENDING_REVIEW", "Only submitted products can be rejected");
        }
        product.setStatus(ProductStatus.REJECTED);
        product.setRejectionReason(reason);
        return ProductSummaryDto.from(products.save(product));
    }

    private Product require(UUID id) {
        return products.findById(id).orElseThrow(() -> NotFoundException.of("product", id));
    }
}
