package ma.digitalhub.seller.repo;

import ma.digitalhub.seller.SellerVerification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SellerVerificationRepository extends JpaRepository<SellerVerification, UUID> {

    List<SellerVerification> findBySellerProfileIdOrderByCreatedAtDesc(UUID sellerProfileId);
}
