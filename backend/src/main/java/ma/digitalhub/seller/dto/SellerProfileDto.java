package ma.digitalhub.seller.dto;

import ma.digitalhub.seller.SellerProfile;
import ma.digitalhub.seller.SellerStatus;
import ma.digitalhub.seller.SubscriptionPlan;

import java.time.OffsetDateTime;
import java.util.UUID;

public record SellerProfileDto(
        UUID id,
        String displayName,
        SellerStatus status,
        String rejectionReason,
        SubscriptionPlan subscriptionPlan,
        OffsetDateTime verifiedAt,
        OffsetDateTime createdAt
) {
    public static SellerProfileDto from(SellerProfile profile) {
        return new SellerProfileDto(
                profile.getId(),
                profile.getDisplayName(),
                profile.getStatus(),
                profile.getRejectionReason(),
                profile.getSubscriptionPlan(),
                profile.getVerifiedAt(),
                profile.getCreatedAt());
    }
}
