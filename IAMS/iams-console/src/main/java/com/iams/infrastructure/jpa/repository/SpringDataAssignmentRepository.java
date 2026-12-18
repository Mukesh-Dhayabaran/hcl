package com.iams.infrastructure.jpa.repository;

import com.iams.infrastructure.jpa.entity.AssignmentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;

public interface SpringDataAssignmentRepository
        extends JpaRepository<AssignmentEntity, Integer> {

    Optional<AssignmentEntity> findFirstByAsset_IdAndReturnDateIsNull(
            Long assetId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update AssignmentEntity assignment
               set assignment.returnDate = :returnDate
             where assignment.id = :assignmentId
               and assignment.returnDate is null
            """)
    int recordReturn(
            @Param("assignmentId") int assignmentId,
            @Param("returnDate") LocalDate returnDate);
}
