package com.iams.application.port;

import com.iams.domain.model.Warranty;

import java.util.List;
import java.util.Optional;

public interface WarrantyRepository {

    Warranty create(Warranty warranty);

    Optional<Warranty> findById(int warrantyId);

    Optional<Warranty> findByAssetId(Long assetId);

    List<Warranty> findAll();
}
