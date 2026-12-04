package com.hostel.outpass.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "outpass", indexes = {
        @Index(name = "idx_outpass_status_departure", columnList = "status, planned_departure"),
        @Index(name = "idx_outpass_status_return", columnList = "status, planned_return"),
        @Index(name = "idx_outpass_student", columnList = "student_id")
})
@Getter
@Setter
@NoArgsConstructor
public class Outpass {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PassType type;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(name = "planned_departure", nullable = false)
    private Instant plannedDeparture;

    @Column(name = "planned_return", nullable = false)
    private Instant plannedReturn;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PassStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "parent_status", nullable = false)
    private ApprovalStatus parentStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "warden_status", nullable = false)
    private ApprovalStatus wardenStatus;

    /** True when the warden approved without the parent's response. */
    @Column(name = "is_override", nullable = false)
    private boolean override;

    @Column(name = "override_reason", length = 500)
    private String overrideReason;

    /** Points to stored_files.id. Required for SPECIAL passes. */
    @Column(name = "supporting_doc_file_id")
    private UUID supportingDocFileId;

    @Column(name = "exit_at")
    private Instant exitAt;

    @Column(name = "return_at")
    private Instant returnAt;

    @ManyToOne
    @JoinColumn(name = "exit_guard_id")
    private User exitGuard;

    @ManyToOne
    @JoinColumn(name = "return_guard_id")
    private User returnGuard;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** Optimistic locking: stops a double gate scan or two simultaneous approvals corrupting state. */
    @Version
    private Long version;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
