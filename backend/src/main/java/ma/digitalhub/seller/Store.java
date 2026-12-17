package ma.digitalhub.seller;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import ma.digitalhub.shared.domain.BaseEntity;

@Entity
@Table(name = "stores")
@Getter
@Setter
public class Store extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_profile_id", nullable = false)
    private SellerProfile sellerProfile;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column
    private String tagline;

    @Column
    private String description;

    @Column(name = "logo_storage_key")
    private String logoStorageKey;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private StoreStatus status = StoreStatus.ACTIVE;

    public String publicSlug() {
        return slug;
    }
}
