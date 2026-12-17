package ma.digitalhub.catalog.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.digitalhub.catalog.DigitalAsset;
import ma.digitalhub.catalog.dto.AssetDto;
import ma.digitalhub.catalog.dto.LicenseKeyImportRequest;
import ma.digitalhub.catalog.service.DigitalAssetService;
import ma.digitalhub.catalog.service.ProductService;
import ma.digitalhub.licensing.service.LicenseInventoryService;
import ma.digitalhub.shared.security.AuthHelper;
import ma.digitalhub.seller.SellerProfile;
import ma.digitalhub.seller.service.SellerService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

/** License inventory + deliverable file management for sellers. */
@RestController
@RequestMapping("/api/v1/seller/products/{productId}")
@RequiredArgsConstructor
public class SellerInventoryController {

    private final LicenseInventoryService licenseInventory;
    private final DigitalAssetService digitalAssetService;
    private final ProductService productService;
    private final SellerService sellerService;

    @PostMapping("/license-keys")
    public LicenseInventoryService.LicenseKeyImportResult importKeys(
            @PathVariable UUID productId,
            @Valid @RequestBody LicenseKeyImportRequest request) {
        var product = productService.requireOwned(currentSeller().getId(), productId);
        return licenseInventory.importKeys(product, request.keys());
    }

    @GetMapping("/inventory")
    public LicenseInventoryService.LicenseInventoryDto inventory(@PathVariable UUID productId) {
        productService.requireOwned(currentSeller().getId(), productId);
        return licenseInventory.inventoryOf(productId);
    }

    @PostMapping("/assets")
    @ResponseStatus(HttpStatus.CREATED)
    public AssetDto uploadAsset(@PathVariable UUID productId,
                                @RequestParam("file") MultipartFile file,
                                @RequestParam(name = "type", defaultValue = "DELIVERABLE")
                                DigitalAsset.AssetType type) {
        return digitalAssetService.upload(currentSeller().getId(), productId, type, file);
    }

    @GetMapping("/assets")
    public List<AssetDto> assets(@PathVariable UUID productId) {
        return digitalAssetService.list(currentSeller().getId(), productId);
    }

    private SellerProfile currentSeller() {
        return sellerService.requireProfileOf(AuthHelper.requireCurrent().userId());
    }
}
