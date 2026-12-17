package ma.digitalhub.catalog.repo;

import ma.digitalhub.catalog.DigitalAsset;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DigitalAssetRepository extends JpaRepository<DigitalAsset, UUID> {

    List<DigitalAsset> findByProductIdOrderByCreatedAtDesc(UUID productId);

    List<DigitalAsset> findByProductIdAndAssetType(UUID productId, DigitalAsset.AssetType assetType);

    boolean existsByProductIdAndAssetType(UUID productId, DigitalAsset.AssetType assetType);
}
