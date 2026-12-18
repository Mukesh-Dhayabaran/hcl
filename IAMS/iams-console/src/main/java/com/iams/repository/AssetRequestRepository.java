package com.iams.repository;

import com.iams.domain.model.AssetRequest;

import java.util.List;
import java.util.Optional;

public class AssetRequestRepository implements CrudRepository<AssetRequest, Long> {

    private final InMemoryRepository<AssetRequest, Long> repository =
            new InMemoryRepository<>(AssetRequest::getRequestId);

    @Override
    public AssetRequest save(AssetRequest entity) {
        if (entity == null) {
            throw new IllegalArgumentException(
                    "Asset request cannot be null"
            );
        }
        return repository.save(entity);
    }

    @Override
    public Optional<AssetRequest> findById(Long id) {
        return repository.findById(id);
    }

    @Override
    public List<AssetRequest> findAll() {
        return repository.findAll();
    }

    @Override
    public boolean deleteById(Long id) {
        return repository.deleteById(id);
    }

    @Override
    public boolean existsById(Long id) {
        return repository.existsById(id);
    }
}
