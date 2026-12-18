import com.iams.domain.model.Asset;
import org.junit.jupiter.api.Test;
import com.iams.repository.CrudRepository;
import com.iams.repository.InMemoryRepository;
import com.iams.infrastructure.csv.AssetCsvLoader;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class AssetCsvLoaderTest {

    @Test
    void loadsSeedAssetsFromClasspathCsv() throws IOException {
        CrudRepository<Asset, Long> repository =
                new InMemoryRepository<>(Asset::getId);

        new AssetCsvLoader().load(repository);

        List<Asset> assets = repository.findAll();
        assertEquals(5, assets.size());
        assertEquals(1L, assets.get(0).getAssetId());
        assertEquals("AST-001", assets.get(0).getAssetTag());
        assertEquals("Dell Laptop", assets.get(0).getAssetName());
        assertEquals("Laptop", assets.get(0).getCategory());
        assertEquals("AVAILABLE", assets.get(0).getStatus());
    }

    @Test
    void loadsAllSeedAssetIds() throws IOException {
        CrudRepository<Asset, Long> repository =
                new InMemoryRepository<>(Asset::getId);

        new AssetCsvLoader().load(repository);

        for (int id = 1; id <= 5; id++) {
            Asset asset = repository.findById((long) id).orElse(null);
            assertNotNull(asset);
            assertEquals((long) id, asset.getAssetId());
        }
    }
}
