
package com.iams.domain.model;

import java.time.LocalDate;
import java.util.Objects;

public class Assignment extends BaseEntity {

    private Long assetId;
    private int employeeId;
    private LocalDate assignmentDate;
    private LocalDate returnDate;
    private Long assetRequestId;

    public Assignment(int assignmentId, Long assetId, int employeeId,
                      LocalDate assignmentDate, LocalDate returnDate) {
        this(assignmentId, assetId, employeeId, assignmentDate, returnDate, null);
    }

    public Assignment(
            int assignmentId,
            Long assetId,
            int employeeId,
            LocalDate assignmentDate,
            LocalDate returnDate,
            Long assetRequestId) {
        super(assignmentId);
        this.assetId = Objects.requireNonNull(
                assetId,
                "Asset ID cannot be null"
        );
        this.employeeId = employeeId;
        this.assignmentDate = assignmentDate;
        this.returnDate = returnDate;
        this.assetRequestId = assetRequestId;
    }

    public int getAssignmentId() {
        return getId();
    }

    public Long getAssetId() {
        return assetId;
    }

    public int getEmployeeId() {
        return employeeId;
    }

    public LocalDate getAssignmentDate() {
        return assignmentDate;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    public Long getAssetRequestId() {
        return assetRequestId;
    }

    public void setReturnDate(LocalDate returnDate) {
        this.returnDate = returnDate;
    }
}
