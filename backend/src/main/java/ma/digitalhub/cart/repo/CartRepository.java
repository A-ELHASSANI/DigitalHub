package ma.digitalhub.cart.repo;

import ma.digitalhub.cart.Cart;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CartRepository extends JpaRepository<Cart, UUID> {

    Optional<Cart> findByUserIdAndStatus(UUID userId, ma.digitalhub.cart.CartStatus status);
}
