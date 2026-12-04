package com.hostel.outpass.repository;

import com.hostel.outpass.entity.ApprovalStatus;
import com.hostel.outpass.entity.Outpass;
import com.hostel.outpass.entity.PassStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OutpassRepository extends JpaRepository<Outpass, Long> {

    List<Outpass> findByStudentIdOrderByCreatedAtDesc(Long studentId);

    List<Outpass> findByStatusAndWardenStatusOrderByCreatedAtAsc(PassStatus status, ApprovalStatus wardenStatus);

    @Query("""
            select o from Outpass o
            where o.status = :status
              and o.parentStatus = :parentStatus
              and o.student.id in (select l.student.id from ParentStudentLink l where l.parent.id = :parentId)
            order by o.createdAt asc
            """)
    List<Outpass> findPendingForParent(@Param("parentId") Long parentId,
                                       @Param("status") PassStatus status,
                                       @Param("parentStatus") ApprovalStatus parentStatus);

    @Query("""
            select o from Outpass o
            where o.student.id in (select l.student.id from ParentStudentLink l where l.parent.id = :parentId)
            order by o.createdAt desc
            """)
    List<Outpass> findAllForParent(@Param("parentId") Long parentId);

    List<Outpass> findTop100ByOrderByCreatedAtDesc();

    List<Outpass> findTop100ByStatusOrderByCreatedAtDesc(PassStatus status);

    List<Outpass> findByStudentIdAndStatusIn(Long studentId, Collection<PassStatus> statuses);

    List<Outpass> findByStatusAndPlannedReturnBefore(PassStatus status, Instant time);

    List<Outpass> findByStatusAndPlannedDepartureBefore(PassStatus status, Instant time);

    Optional<Outpass> findFirstBySupportingDocFileId(UUID fileId);
}
