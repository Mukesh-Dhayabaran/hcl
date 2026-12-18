package com.iams.infrastructure.inmemory;

import com.iams.application.port.WarrantyRepository;
import com.iams.domain.model.Warranty;
import com.iams.exception.WarrantyConflictException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
@Profile("in-memory")
public class InMemoryWarrantyRepository implements WarrantyRepository {

    private final Map<Integer, Warranty> warranties = new LinkedHashMap<>();
    private int nextId = 1;

    @Override
    public synchronized Warranty create(Warranty warranty) {
        if (findByAssetId(warranty.getAssetId()).isPresent()) {
            throw new WarrantyConflictException(
                    "Asset already has a registered warranty."
            );
        }
        if (nextId <= 0) {
            throw new IllegalStateException(
                    "No warranty IDs remain in the supported integer range."
            );
        }
        int id = nextId;
        nextId = id == Integer.MAX_VALUE ? -1 : id + 1;
        Warranty persisted = new Warranty(
                id,
                warranty.getAssetId(),
                warranty.getExpiryDate()
        );
        warranties.put(id, persisted);
        return persisted;
    }

    @Override
    public synchronized Optional<Warranty> findById(int warrantyId) {
        return Optional.ofNullable(warranties.get(warrantyId));
    }

    @Override
    public synchronized Optional<Warranty> findByAssetId(Long assetId) {
        return warranties.values().stream()
                .filter(warranty -> warranty.getAssetId().equals(assetId))
                .findFirst();
    }

    @Override
    public synchronized List<Warranty> findAll() {
        return List.copyOf(warranties.values());
    }
}
