package ma.digitalhub.cart.service;

import lombok.RequiredArgsConstructor;
import ma.digitalhub.cart.Cart;
import ma.digitalhub.cart.CartItem;
import ma.digitalhub.cart.CartStatus;
import ma.digitalhub.cart.dto.CartDto;
import ma.digitalhub.cart.repo.CartItemRepository;
import ma.digitalhub.cart.repo.CartRepository;
import ma.digitalhub.catalog.Product;
import ma.digitalhub.catalog.service.ProductService;
import ma.digitalhub.shared.error.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * One ACTIVE cart per user (partial unique index carts_user_active_uk).
 * Prices are snapshotted on add and refreshed on read — checkout re-validates
 * again in Increment 2 before payment.
 */
@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository carts;
    private final CartItemRepository cartItems;
    private final ProductService productService;

    @Transactional
    public CartDto view(UUID userId) {
        Cart cart = getOrCreate(userId);
        List<CartItem> items = cartItems.findByCartIdOrderByCreatedAtDesc(cart.getId());

        // price snapshot refresh (product price may have changed)
        items.forEach(this::refreshSnapshotIfStale);

        return toDto(cart.getId().toString(), items);
    }

    @Transactional
    public CartDto addItem(UUID userId, UUID productId, int quantity) {
        Cart cart = getOrCreate(userId);
        Product product = productService.requireActiveProduct(productId);

        CartItem item = cartItems.findByCartIdAndProductId(cart.getId(), product.getId())
                .orElseGet(() -> {
                    CartItem fresh = new CartItem();
                    fresh.setCart(cart);
                    fresh.setProduct(product);
                    fresh.setTitleSnapshot(product.getTitle());
                    fresh.setUnitPriceSnapshot(product.getPriceAmount());
                    return fresh;
                });
        item.setTitleSnapshot(product.getTitle());
        item.setUnitPriceSnapshot(product.getPriceAmount());
        item.setQuantity(Math.min(10, item.getQuantity() + quantity));
        cartItems.save(item);
        return view(userId);
    }

    @Transactional
    public CartDto updateItem(UUID userId, UUID itemId, int quantity) {
        CartItem item = requireOwnedItem(userId, itemId);
        item.setQuantity(quantity);
        cartItems.save(item);
        return view(userId);
    }

    @Transactional
    public CartDto removeItem(UUID userId, UUID itemId) {
        cartItems.delete(requireOwnedItem(userId, itemId));
        return view(userId);
    }

    @Transactional
    public void clear(UUID userId) {
        Cart cart = carts.findByUserIdAndStatus(userId, CartStatus.ACTIVE).orElse(null);
        if (cart != null) {
            cartItems.deleteByCartId(cart.getId());
        }
    }

    // used by checkout in Increment 2
    @Transactional
    public List<CartItem> itemsOf(UUID userId) {
        return carts.findByUserIdAndStatus(userId, CartStatus.ACTIVE)
                .map(cart -> cartItems.findByCartIdOrderByCreatedAtDesc(cart.getId()))
                .orElse(List.of());
    }

    private Cart getOrCreate(UUID userId) {
        return carts.findByUserIdAndStatus(userId, CartStatus.ACTIVE)
                .orElseGet(() -> {
                    Cart cart = new Cart();
                    cart.setUser(userRef(userId));
                    cart.setStatus(CartStatus.ACTIVE);
                    return carts.save(cart);
                });
    }

    private ma.digitalhub.identity.User userRef(UUID userId) {
        ma.digitalhub.identity.User user = new ma.digitalhub.identity.User();
        user.setId(userId);
        return user;
    }

    private CartItem requireOwnedItem(UUID userId, UUID itemId) {
        return cartItems.findByIdAndCartUserId(itemId, userId)
                .orElseThrow(() -> NotFoundException.of("cart item", itemId));
    }

    private void refreshSnapshotIfStale(CartItem item) {
        Product product = item.getProduct();
        if (product.getPriceAmount().compareTo(item.getUnitPriceSnapshot()) != 0
                || !product.getTitle().equals(item.getTitleSnapshot())) {
            item.setUnitPriceSnapshot(product.getPriceAmount());
            item.setTitleSnapshot(product.getTitle());
            cartItems.save(item);
        }
    }

    private CartDto toDto(String cartId, List<CartItem> items) {
        List<CartDto.CartItemDto> itemDtos = items.stream().map(item -> new CartDto.CartItemDto(
                item.getId().toString(),
                item.getProduct().getId().toString(),
                item.getTitleSnapshot(),
                item.getUnitPriceSnapshot(),
                item.getQuantity(),
                item.getUnitPriceSnapshot()
                        .multiply(java.math.BigDecimal.valueOf(item.getQuantity()))
                        .setScale(2, java.math.RoundingMode.HALF_UP),
                item.getProduct().getStore().getName(),
                item.getProduct().getStore().getSlug(),
                item.getProduct().getDeliveryType().name()
        )).toList();

        java.math.BigDecimal subtotal = itemDtos.stream()
                .map(CartDto.CartItemDto::lineTotal)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add)
                .setScale(2, java.math.RoundingMode.HALF_UP);

        // per-seller grouping (LinkedHashMap keeps display order stable)
        Map<String, CartDto.StoreGroupDto> groups = new LinkedHashMap<>();
        for (CartDto.CartItemDto item : itemDtos) {
            CartDto.StoreGroupDto group = groups.get(item.storeSlug());
            java.math.BigDecimal newSubtotal = (group == null)
                    ? item.lineTotal()
                    : group.subtotal().add(item.lineTotal());
            groups.put(item.storeSlug(), new CartDto.StoreGroupDto(
                    item.storeName(), item.storeSlug(), newSubtotal));
        }

        String currency = itemDtos.isEmpty() ? "MAD" : items.get(0).getProduct().getCurrency();
        int count = items.stream().mapToInt(CartItem::getQuantity).sum();
        return new CartDto(cartId, itemDtos, subtotal, currency,
                List.copyOf(groups.values()), count);
    }
}
