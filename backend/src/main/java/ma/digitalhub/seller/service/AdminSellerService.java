package ma.digitalhub.seller.service;

import lombok.RequiredArgsConstructor;
import ma.digitalhub.seller.SellerProfile;
import ma.digitalhub.seller.SellerStatus;
import ma.digitalhub.seller.dto.RejectRequest;
import ma.digitalhub.seller.repo.SellerProfileRepository;
import ma.digitalhub.shared.error.ConflictException;
import ma.digitalhub.shared.error.NotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

/**
 * Admin-side seller verification. Approval grants the SELLER role (idempotent).
 */
@Service
@RequiredArgsConstructor
public class AdminSellerService {

    private final SellerProfileRepository sellerProfiles;
    private final SellerService sellerService;

    public Page<SellerProfile> list(SellerStatus status, Pageable pageable) {
        return sellerProfiles.findByStatus(status, pageable);
    }

    public SellerProfile byId(UUID id) {
        return sellerProfiles.findById(id)
                .orElseThrow(() -> NotFoundException.of("seller", id));
    }

    @Transactional
    public SellerProfile approve(UUID sellerProfileId) {
        SellerProfile profile = byId(sellerProfileId);
        if (profile.getStatus() == SellerStatus.VERIFIED) {
            throw new ConflictException("ALREADY_VERIFIED", "Seller is already verified");
        }
        profile.setStatus(SellerStatus.VERIFIED);
        profile.setVerifiedAt(OffsetDateTime.now(ZoneOffset.UTC));
        profile.setRejectionReason(null);
        SellerProfile saved = sellerProfiles.save(profile);
        sellerService.grantSellerRole(saved);
        return saved;
    }

    @Transactional
    public SellerProfile reject(UUID sellerProfileId, RejectRequest request) {
        SellerProfile profile = byId(sellerProfileId);
        if (profile.getStatus() == SellerStatus.VERIFIED) {
            throw new ConflictException("ALREADY_VERIFIED",
                    "Verified sellers must be suspended, not rejected");
        }
        profile.setStatus(SellerStatus.REJECTED);
        profile.setRejectionReason(request.reason());
        return sellerProfiles.save(profile);
    }

    @Transactional
    public SellerProfile suspend(UUID sellerProfileId, RejectRequest request) {
        SellerProfile profile = byId(sellerProfileId);
        profile.setStatus(SellerStatus.SUSPENDED);
        profile.setRejectionReason(request.reason());
        return sellerProfiles.save(profile);
    }
}
