package ma.digitalhub.catalog.dto;

import ma.digitalhub.catalog.DigitalAsset;

import java.util.UUID;

public record AssetDto(
        UUID id,
        DigitalAsset.AssetType assetType,
        String originalFilename,
        String mimeType,
        long bytesSize,
        String checksumSha256,
        DigitalAsset.AntivirusStatus antivirusStatus
) {
    public static AssetDto from(DigitalAsset a) {
        return new AssetDto(a.getId(), a.getAssetType(), a.getOriginalFilename(),
                a.getMimeType(), a.getBytesSize(), a.getChecksumSha256(), a.getAntivirusStatus());
    }
}
