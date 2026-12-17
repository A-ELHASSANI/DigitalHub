package ma.digitalhub.seller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.digitalhub.seller.dto.SellerApplyRequest;
import ma.digitalhub.seller.dto.SellerProfileDto;
import ma.digitalhub.seller.dto.StoreCreateRequest;
import ma.digitalhub.seller.dto.StoreDto;
import ma.digitalhub.seller.service.SellerService;
import ma.digitalhub.shared.security.AuthHelper;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Seller self-service endpoints. `apply` and `me` are open to any
 * authenticated user (see SecurityConfig) — the SELLER role is only granted
 * after an admin approves the profile.
 */
@RestController
@RequestMapping("/api/v1/seller")
@RequiredArgsConstructor
public class SellerController {

    private final SellerService sellerService;

    @PostMapping("/apply")
    public ResponseEntity<SellerProfileDto> apply(@Valid @RequestBody SellerApplyRequest request) {
        SellerProfile profile = sellerService.apply(AuthHelper.requireCurrent().userId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(SellerProfileDto.from(profile));
    }

    @GetMapping("/me")
    public ResponseEntity<SellerProfileDto> me() {
        SellerProfile profile = sellerService.profileOf(AuthHelper.requireCurrent().userId());
        return profile == null
                ? ResponseEntity.noContent().build()
                : ResponseEntity.ok(SellerProfileDto.from(profile));
    }

    @PostMapping("/stores")
    public ResponseEntity<StoreDto> createStore(@Valid @RequestBody StoreCreateRequest request) {
        var principal = AuthHelper.requireCurrent();
        var profile = sellerService.requireProfileOf(principal.userId());
        Store store = sellerService.createStore(profile, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(StoreDto.from(store));
    }

    @GetMapping("/stores")
    public List<StoreDto> myStores() {
        var principal = AuthHelper.requireCurrent();
        var profile = sellerService.requireProfileOf(principal.userId());
        return sellerService.storesOf(profile.getId()).stream()
                .map(StoreDto::from)
                .toList();
    }
}
