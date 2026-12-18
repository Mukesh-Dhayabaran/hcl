package com.iams.application.port;

import com.iams.domain.model.AssetRequest;

import java.util.List;
import java.util.Optional;

public interface AssetRequestRepository {

    AssetRequest save(AssetRequest request);

    Optional<AssetRequest> findByRequestId(Long requestId);

    List<AssetRequest> findByEmployeeId(int employeeId);

    List<AssetRequest> findPendingRequests();

    boolean saveDecisionIfPending(AssetRequest request);
}
