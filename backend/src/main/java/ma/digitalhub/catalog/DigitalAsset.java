package ma.digitalhub.catalog;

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
@Table(name = "digital_assets")
@Getter
@Setter
public class DigitalAsset extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "asset_type", nullable = false)
    @Enumerated(EnumType.STRING)
    private AssetType assetType;

    @Column(name = "storage_key", nullable = false)
    private String storageKey;

    @Column(name = "original_filename", nullable = false)
    private String originalFilename;

    @Column(name = "mime_type", nullable = false)
    private String mimeType;

    @Column(name = "bytes_size", nullable = false)
    private long bytesSize;

    @Column(name = "checksum_sha256", nullable = false, length = 64)
    private String checksumSha256;

    @Column(name = "antivirus_status", nullable = false)
    @Enumerated(EnumType.STRING)
    private AntivirusStatus antivirusStatus = AntivirusStatus.PENDING;

    public enum AssetType {
        DELIVERABLE, PREVIEW
    }

    public enum AntivirusStatus {
        PENDING, CLEAN, INFECTED
    }
}
