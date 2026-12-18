package com.iams.infrastructure.inmemory;

import com.iams.application.port.AssetRequestRepository;
import com.iams.domain.model.AssetRequest;
import com.iams.repository.CrudRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
@Profile("in-memory")
public class InMemoryAssetRequestRepository
        implements AssetRequestRepository, CrudRepository<AssetRequest, Long> {

    private final Map<Long, AssetRequest> requests = new LinkedHashMap<>();
    private final Map<Long, AssetRequest.Status> persistedStatuses =
            new LinkedHashMap<>();
    private long nextRequestId = 1L;
    private boolean requestIdsExhausted;

    @Override
    public synchronized AssetRequest save(AssetRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Asset request cannot be null");
        }
        if (request.getRequestId() == null) {
            if (requestIdsExhausted) {
                throw new IllegalStateException(
                        "No request IDs remain in the supported long range."
                );
            }
            long assignedId = nextRequestId;
            request.assignRequestId(assignedId);
            advanceSequenceAfter(assignedId);
        } else {
            advanceSequencePast(request.getRequestId());
        }
        requests.put(request.getRequestId(), request);
        persistedStatuses.put(request.getRequestId(), request.getStatus());
        return request;
    }

    @Override
    public synchronized Optional<AssetRequest> findByRequestId(Long requestId) {
        return findById(requestId);
    }

    @Override
    public synchronized Optional<AssetRequest> findById(Long requestId) {
        return Optional.ofNullable(requests.get(requestId));
    }

    @Override
    public synchronized List<AssetRequest> findByEmployeeId(int employeeId) {
        return requests.values().stream()
                .filter(request -> request.getEmployeeId() == employeeId)
                .toList();
    }

    @Override
    public synchronized List<AssetRequest> findPendingRequests() {
        return requests.values().stream()
                .filter(request -> request.getStatus() == AssetRequest.Status.PENDING)
                .toList();
    }

    @Override
    public synchronized boolean saveDecisionIfPending(AssetRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Asset request cannot be null");
        }
        Long requestId = request.getRequestId();
        if (!requests.containsKey(requestId)
                || persistedStatuses.get(requestId) != AssetRequest.Status.PENDING
                || request.getStatus() == AssetRequest.Status.PENDING) {
            return false;
        }
        requests.put(requestId, request);
        persistedStatuses.put(requestId, request.getStatus());
        return true;
    }

    @Override
    public synchronized List<AssetRequest> findAll() {
        return new ArrayList<>(requests.values());
    }

    @Override
    public synchronized boolean deleteById(Long requestId) {
        persistedStatuses.remove(requestId);
        return requests.remove(requestId) != null;
    }

    @Override
    public synchronized boolean existsById(Long requestId) {
        return requests.containsKey(requestId);
    }

    private void advanceSequenceAfter(long assignedId) {
        if (assignedId == Long.MAX_VALUE) {
            requestIdsExhausted = true;
        } else {
            nextRequestId = assignedId + 1L;
        }
    }

    private void advanceSequencePast(long persistedId) {
        if (persistedId >= nextRequestId) {
            if (persistedId == Long.MAX_VALUE) {
                requestIdsExhausted = true;
            } else {
                nextRequestId = persistedId + 1L;
            }
        }
    }
}
