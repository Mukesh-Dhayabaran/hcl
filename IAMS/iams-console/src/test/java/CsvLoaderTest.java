import com.iams.domain.model.Asset;
import com.iams.repository.CrudRepository;
import com.iams.repository.InMemoryRepository;
import com.iams.infrastructure.csv.AssetCsvLoader;

import java.io.IOException;

public class CsvLoaderTest {

    public static void main(String[] args) throws IOException {
        CrudRepository<Asset, Long> repository =
                new InMemoryRepository<>(Asset::getId);

        AssetCsvLoader loader = new AssetCsvLoader();
        loader.load(repository);

        System.out.println("Assets loaded: "
                + repository.findAll().size());

        for (Asset asset : repository.findAll()) {
            System.out.println(
                    asset.getId() + " | "
                            + asset.getAssetTag() + " | "
                            + asset.getAssetName()
            );
        }
    }
}