package ma.digitalhub.seller.repo;

import ma.digitalhub.seller.Store;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StoreRepository extends JpaRepository<Store, UUID> {

    Optional<Store> findBySlugIgnoreCase(String slug);

    List<Store> findBySellerProfileIdOrderByCreatedAtDesc(UUID sellerProfileId);

    boolean existsBySlugIgnoreCase(String slug);

    Optional<Store> findByIdAndSellerProfileId(UUID id, UUID sellerProfileId);
}
