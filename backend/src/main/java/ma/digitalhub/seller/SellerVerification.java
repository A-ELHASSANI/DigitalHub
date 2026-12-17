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

/**
 * KYB/KYC document attached to a seller application. Files live in private
 * storage; only the storage key is stored here.
 */
@Entity
@Table(name = "seller_verifications")
@Getter
@Setter
public class SellerVerification extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_profile_id", nullable = false)
    private SellerProfile sellerProfile;

    @Column(name = "document_type", nullable = false)
    @Enumerated(EnumType.STRING)
    private DocumentType documentType;

    @Column(name = "storage_key", nullable = false)
    private String storageKey;

    @Column(name = "original_filename", nullable = false)
    private String originalFilename;

    @Column(name = "mime_type", nullable = false)
    private String mimeType;

    @Column(name = "bytes_size", nullable = false)
    private long bytesSize;

    @Column
    private String note;

    public enum DocumentType {
        ID_DOCUMENT, BUSINESS_REGISTRATION, TAX_CERTIFICATE, AUTHORIZATION_PROOF, OTHER
    }
}
