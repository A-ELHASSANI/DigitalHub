package ma.digitalhub.cart.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Cart view with a per-seller grouping — the buyer sees up front that this is
 * a multi-seller cart (one payment, independent seller earnings later).
 */
public record CartDto(
        String cartId,
        List<CartItemDto> items,
        BigDecimal subtotalAmount,
        String currency,
        List<StoreGroupDto> storeGroups,
        int itemCount
) {

    public record CartItemDto(
            String itemId,
            String productId,
            String title,
            BigDecimal unitPrice,
            int quantity,
            BigDecimal lineTotal,
            String storeName,
            String storeSlug,
            String deliveryType
    ) {
    }

    public record StoreGroupDto(
            String storeName,
            String storeSlug,
            BigDecimal subtotal
    ) {
    }
}
