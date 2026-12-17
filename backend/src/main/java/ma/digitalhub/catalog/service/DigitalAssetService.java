package ma.digitalhub.catalog.service;

import lombok.RequiredArgsConstructor;
import ma.digitalhub.catalog.DigitalAsset;
import ma.digitalhub.catalog.Product;
import ma.digitalhub.catalog.dto.AssetDto;
import ma.digitalhub.catalog.repo.DigitalAssetRepository;
import ma.digitalhub.shared.config.StorageProperties;
import ma.digitalhub.shared.error.BusinessException;
import ma.digitalhub.shared.storage.StorageService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Deliverable/preview uploads: strict MIME whitelist, size cap, SHA-256
 * recorded, stored privately, antivirus quarantined until Increment 2's scan
 * hook (status PENDING must NOT be downloadable — enforced in Increment 2).
 */
@Service
@RequiredArgsConstructor
public class DigitalAssetService {

    /** Digital-goods relevant types only — extend with care. */
    private static final Set<String> ALLOWED_MIME = Set.of(
            "application/pdf", "application/zip", "application/x-zip-compressed",
            "application/octet-stream",
            "image/png", "image/jpeg", "image/webp",
            "video/mp4", "text/plain", "text/markdown", "application/json");

    private final DigitalAssetRepository assets;
    private final ProductService productService;
    private final StorageService storage;
    private final StorageProperties storageProperties;

    @Transactional
    public AssetDto upload(UUID sellerProfileId, UUID productId,
                           DigitalAsset.AssetType type, MultipartFile file) {
        Product product = productService.requireOwned(sellerProfileId, productId);
        if (file == null || file.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "EMPTY_FILE", "Uploaded file is empty");
        }
        String mimeType = file.getContentType() == null
                ? "application/octet-stream" : file.getContentType().toLowerCase(Locale.ROOT);
        if (!ALLOWED_MIME.contains(mimeType)) {
            throw new BusinessException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_TYPE",
                    "Allowed types: PDF, ZIP, PNG/JPEG/WebP, MP4, TXT/MD/JSON — got " + mimeType);
        }
        long maxBytes = storageProperties.maxUploadMb() * 1024L * 1024L;
        if (file.getSize() > maxBytes) {
            throw new BusinessException(HttpStatus.PAYLOAD_TOO_LARGE, "FILE_TOO_LARGE",
                    "Max upload size is " + storageProperties.maxUploadMb() + " MB");
        }

        String key = "products/" + product.getId() + "/assets/" + UUID.randomUUID()
                + extensionOf(file.getOriginalFilename());
        try (var input = file.getInputStream()) {
            byte[] bytes = input.readAllBytes();
            storage.store(key, new java.io.ByteArrayInputStream(bytes), bytes.length);
            String checksum = sha256(bytes);

            DigitalAsset asset = new DigitalAsset();
            asset.setProduct(product);
            asset.setAssetType(type);
            asset.setStorageKey(key);
            asset.setOriginalFilename(safeName(file.getOriginalFilename()));
            asset.setMimeType(mimeType);
            asset.setBytesSize(bytes.length);
            asset.setChecksumSha256(checksum);
            return AssetDto.from(assets.save(asset));
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "UPLOAD_FAILED",
                    "Failed to store the uploaded file");
        }
    }

    public List<AssetDto> list(UUID sellerProfileId, UUID productId) {
        productService.requireOwned(sellerProfileId, productId);
        return assets.findByProductIdOrderByCreatedAtDesc(productId).stream()
                .map(AssetDto::from)
                .toList();
    }

    @Transactional
    public void delete(UUID sellerProfileId, UUID productId, UUID assetId) {
        Product product = productService.requireOwned(sellerProfileId, productId);
        DigitalAsset asset = assets.findById(assetId)
                .filter(a -> a.getProduct().getId().equals(product.getId()))
                .orElseThrow(() -> ma.digitalhub.shared.error.NotFoundException.of("asset", assetId));
        assets.delete(asset);
        storage.delete(asset.getStorageKey());
    }

    private static String extensionOf(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        String ext = filename.substring(filename.lastIndexOf('.'));
        return ext.matches("\\.[A-Za-z0-9]{1,10}") ? ext : "";
    }

    private static String safeName(String filename) {
        String safe = filename == null ? "file" : filename.replaceAll("[^A-Za-z0-9._-]", "_");
        return safe.length() > 255 ? safe.substring(0, 255) : safe;
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
