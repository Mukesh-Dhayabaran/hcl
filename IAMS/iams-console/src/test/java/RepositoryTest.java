import com.iams.domain.model.Asset;
import com.iams.repository.CrudRepository;
import com.iams.repository.InMemoryRepository;

public class RepositoryTest {

    public static void main(String[] args) {
        CrudRepository<Asset, Long> repository =
                new InMemoryRepository<>(Asset::getId);

        Asset asset = new Asset(
                1, "AST-001", "Dell Laptop", "Laptop", "Available"
        );

        repository.save(asset);

        System.out.println("Saved asset: "
                + repository.findById(1L).orElseThrow().getAssetName());

        System.out.println("Asset count: "
                + repository.findAll().size());

        System.out.println("Exists: "
                + repository.existsById(1L));

        repository.deleteById(1L);

        System.out.println("Exists after deletion: "
                + repository.existsById(1L));
    }
}