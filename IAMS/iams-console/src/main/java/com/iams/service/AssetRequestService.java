package com.iams.service;

import com.iams.application.port.AssetRepository;
import com.iams.application.port.AssetRequestRepository;
import com.iams.application.port.UserRoleLookup;
import com.iams.domain.model.Asset;
import com.iams.domain.model.AssetRequest;
import com.iams.exception.AssetNotFoundException;
import com.iams.exception.AssetRequestNotFoundException;
import com.iams.exception.AssetRequestConflictException;
import com.iams.exception.ValidationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
@Profile({"in-memory", "mysql"})
public class AssetRequestService {

    private final AssetRepository assetRepository;
    private final AssetRequestRepository assetRequestRepository;
    private final UserRoleLookup userRoleLookup;
    private final Clock clock;

    @Autowired
    public AssetRequestService(
            AssetRepository assetRepository,
            AssetRequestRepository assetRequestRepository,
            UserRoleLookup userRoleLookup) {
        this(assetRepository, assetRequestRepository, userRoleLookup, Clock.systemDefaultZone());
    }

    public AssetRequestService(
            AssetRepository assetRepository,
            AssetRequestRepository assetRequestRepository,
            UserRoleLookup userRoleLookup,
            Clock clock) {
        this.assetRepository = assetRepository;
        this.assetRequestRepository = assetRequestRepository;
        this.userRoleLookup = userRoleLookup;
        this.clock = clock;
    }

    /**
     * Keeps caller-assigned IDs for legacy and in-memory callers.
     * MySQL submissions should use the overload without a request ID.
     */
    public AssetRequest submitRequest(
            Long requestId,
            int employeeId,
            Long assetId,
            String justification,
            LocalDate requiredByDate) {
        validateEmployee(employeeId);
        AssetRequest request;
        try {
            request = AssetRequest.create(
                        requestId,
                        assetId,
                        employeeId,
                        LocalDate.now(clock),
                        justification,
                        requiredByDate
                );
        } catch (IllegalArgumentException invalidRequest) {
            throw new ValidationException(invalidRequest.getMessage());
        }
        return persistPendingRequest(request, assetId);
    }

    public AssetRequest submitRequest(
            int employeeId,
            Long assetId,
            String justification,
            LocalDate requiredByDate) {
        validateEmployee(employeeId);
        AssetRequest request;
        try {
            request = AssetRequest.createPending(
                    assetId,
                    employeeId,
                    LocalDate.now(clock),
                    justification,
                    requiredByDate
            );
        } catch (IllegalArgumentException invalidRequest) {
            throw new ValidationException(invalidRequest.getMessage());
        }
        return persistPendingRequest(request, assetId);
    }

    private void validateEmployee(int employeeId) {
        if (employeeId <= 0) {
            throw new ValidationException("Employee ID must be positive.");
        }
        UserRoleLookup.Role role = userRoleLookup.findRoleByUserId(employeeId)
                .orElseThrow(() -> new ValidationException(
                        "Employee not found: " + employeeId
                ));
        if (role != UserRoleLookup.Role.EMPLOYEE) {
            throw new ValidationException(
                    "Only employees can submit asset requests."
            );
        }
    }

    private AssetRequest persistPendingRequest(
            AssetRequest request,
            Long assetId) {
        Asset asset = assetRepository.findById(assetId)
                .orElseThrow(() -> new AssetNotFoundException(
                        "Asset not found: " + assetId
                ));
        if (!Asset.STATUS_AVAILABLE.equals(asset.getStatus())) {
            throw new AssetRequestConflictException(
                    "Only available assets can be requested."
            );
        }
        return assetRequestRepository.save(request);
    }

    public AssetRequest findById(Long requestId) {
        return assetRequestRepository.findByRequestId(requestId)
                .orElseThrow(() -> new AssetRequestNotFoundException(
                        "Asset request not found: " + requestId
                ));
    }

    public List<AssetRequest> findByEmployeeId(int employeeId) {
        if (employeeId <= 0) {
            throw new ValidationException("Employee ID must be positive.");
        }
        return assetRequestRepository.findByEmployeeId(employeeId);
    }

    public List<AssetRequest> findPendingRequests() {
        return assetRequestRepository.findPendingRequests();
    }

}
