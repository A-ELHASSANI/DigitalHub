package ma.digitalhub.cart.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.digitalhub.cart.dto.AddItemRequest;
import ma.digitalhub.cart.dto.CartDto;
import ma.digitalhub.cart.dto.UpdateItemRequest;
import ma.digitalhub.cart.service.CartService;
import ma.digitalhub.shared.security.AuthHelper;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public CartDto view() {
        return cartService.view(currentUserId());
    }

    @PostMapping("/items")
    public CartDto addItem(@Valid @RequestBody AddItemRequest request) {
        return cartService.addItem(currentUserId(), request.productId(), request.quantity());
    }

    @PatchMapping("/items/{itemId}")
    public CartDto updateItem(@PathVariable UUID itemId,
                              @Valid @RequestBody UpdateItemRequest request) {
        return cartService.updateItem(currentUserId(), itemId, request.quantity());
    }

    @DeleteMapping("/items/{itemId}")
    public CartDto removeItem(@PathVariable UUID itemId) {
        return cartService.removeItem(currentUserId(), itemId);
    }

    @DeleteMapping
    public ResponseEntity<Void> clear() {
        cartService.clear(currentUserId());
        return ResponseEntity.noContent().build();
    }

    private UUID currentUserId() {
        return AuthHelper.requireCurrent().userId();
    }
}
