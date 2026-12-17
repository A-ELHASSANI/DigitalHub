package ma.digitalhub.seller.service;

import lombok.RequiredArgsConstructor;
import ma.digitalhub.identity.RoleName;
import ma.digitalhub.identity.User;
import ma.digitalhub.identity.repo.RoleRepository;
import ma.digitalhub.identity.repo.UserRepository;
import ma.digitalhub.seller.SellerProfile;
import ma.digitalhub.seller.SellerStatus;
import ma.digitalhub.seller.Store;
import ma.digitalhub.seller.dto.SellerApplyRequest;
import ma.digitalhub.seller.dto.StoreCreateRequest;
import ma.digitalhub.seller.repo.SellerProfileRepository;
import ma.digitalhub.seller.repo.StoreRepository;
import ma.digitalhub.shared.error.ConflictException;
import ma.digitalhub.shared.error.ForbiddenOperationException;
import ma.digitalhub.shared.error.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Seller onboarding: application (role stays CUSTOMER), then the SELLER role
 * is granted only when an admin approves the profile (AdminSellerService).
 */
@Service
@RequiredArgsConstructor
public class SellerService {

    private final SellerProfileRepository sellerProfiles;
    private final StoreRepository stores;
    private final UserRepository users;
    private final RoleRepository roles;

    @Transactional
    public SellerProfile apply(UUID userId, SellerApplyRequest request) {
        if (sellerProfiles.existsByUserId(userId)) {
            throw new ConflictException("SELLER_PROFILE_EXISTS",
                    "A seller application already exists for this account");
        }
        User user = users.findById(userId)
                .orElseThrow(() -> NotFoundException.of("user", userId));

        SellerProfile profile = new SellerProfile();
        profile.setUser(user);
        profile.setDisplayName(request.displayName().trim());
        profile.setLegalName(request.legalName());
        profile.setIdType(ma.digitalhub.seller.IdType.valueOf(request.idType().name()));
        profile.setIdNumber(request.idNumber().trim());
        profile.setCountry(request.country() == null ? "MA" : request.country().toUpperCase());
        profile.setTaxId(request.taxId());
        profile.setPhone(request.phone());
        profile.setStatus(SellerStatus.PENDING_REVIEW);
        return sellerProfiles.save(profile);
    }

    public SellerProfile profileOf(UUID userId) {
        return sellerProfiles.findByUserId(userId).orElse(null);
    }

    public SellerProfile requireProfileOf(UUID userId) {
        SellerProfile profile = profileOf(userId);
        if (profile == null) {
            throw new NotFoundException("SELLER_PROFILE_NOT_FOUND",
                    "No seller profile — apply first via POST /api/v1/seller/apply");
        }
        return profile;
    }

    @Transactional
    public Store createStore(SellerProfile profile, StoreCreateRequest request) {
        if (profile.getStatus() != SellerStatus.VERIFIED) {
            throw new ForbiddenOperationException("SELLER_NOT_VERIFIED",
                    "Seller verification must be approved before opening a store");
        }
        String slug = request.slug().toLowerCase();
        if (stores.existsBySlugIgnoreCase(slug)) {
            throw new ConflictException("STORE_SLUG_TAKEN", "This store URL is already taken");
        }
        Store store = new Store();
        store.setSellerProfile(profile);
        store.setName(request.name().trim());
        store.setSlug(slug);
        store.setTagline(request.tagline());
        store.setDescription(request.description());
        return stores.save(store);
    }

    public List<Store> storesOf(UUID sellerProfileId) {
        return stores.findBySellerProfileIdOrderByCreatedAtDesc(sellerProfileId);
    }

    public Store requireOwnedStore(UUID sellerProfileId, UUID storeId) {
        return stores.findByIdAndSellerProfileId(storeId, sellerProfileId)
                .orElseThrow(() -> NotFoundException.of("store", storeId));
    }

    /** Called by AdminSellerService on approval — grants the SELLER role. */
    @Transactional
    void grantSellerRole(SellerProfile profile) {
        User user = profile.getUser();
        if (!user.hasRole(RoleName.SELLER)) {
            roles.findByName(RoleName.SELLER).ifPresent(role -> {
                user.getRoles().add(role);
                users.save(user);
            });
        }
    }
}
