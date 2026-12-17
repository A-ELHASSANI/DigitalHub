package ma.digitalhub.catalog.repo;

import ma.digitalhub.catalog.Product;
import ma.digitalhub.catalog.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

public interface ProductRepository extends JpaRepository<Product, UUID> {

    @Query("""
            select p from Product p
            where p.status = :status
              and (:categorySlug is null or p.category.slug = :categorySlug)
              and (:q is null or lower(p.title) like lower(concat('%', :q, '%')))
              and (:minPrice is null or p.priceAmount >= :minPrice)
              and (:maxPrice is null or p.priceAmount <= :maxPrice)
            """)
    Page<Product> search(@Param("status") ProductStatus status,
                         @Param("categorySlug") String categorySlug,
                         @Param("q") String q,
                         @Param("minPrice") BigDecimal minPrice,
                         @Param("maxPrice") BigDecimal maxPrice,
                         Pageable pageable);

    Page<Product> findByStoreSlugIgnoreCaseAndStatus(String storeSlug,
                                                     ProductStatus status,
                                                     Pageable pageable);

    /** All products of a seller across their stores (seller dashboard). */
    Page<Product> findByStoreSellerProfileIdOrderByCreatedAtDesc(UUID sellerProfileId, Pageable pageable);

    long countByStoreSellerProfileIdAndStatusIn(UUID sellerProfileId,
                                                java.util.Collection<ProductStatus> statuses);

    Optional<Product> findByIdAndStoreSellerProfileId(UUID id, UUID sellerProfileId);

    Page<Product> findByStatus(ProductStatus status, Pageable pageable);
}
