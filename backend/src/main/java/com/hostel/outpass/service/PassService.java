package com.hostel.outpass.service;

import com.hostel.outpass.dto.Dtos;
import com.hostel.outpass.entity.*;
import com.hostel.outpass.exception.ApiException;
import com.hostel.outpass.repository.*;
import com.hostel.outpass.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PassService {

    private final OutpassRepository passRepo;
    private final UserRepository userRepo;
    private final StudentProfileRepository profileRepo;
    private final ParentStudentLinkRepository linkRepo;
    private final OverrideAuditRepository auditRepo;
    private final StoredFileRepository fileRepo;
    private final PassStateMachine stateMachine;
    private final NotificationService notifications;
    private final PassMapper mapper;

    // ------------------------------------------------------------------ create

    @Transactional
    public Dtos.PassDto create(AuthUser actor, Dtos.CreatePassRequest req) {
        StudentProfile profile = profileRepo.findByUserId(actor.id())
                .orElseThrow(() -> ApiException.notFound("Student profile not found"));
        assertNotBlacklisted(profile);

        if (!req.plannedReturn().isAfter(req.plannedDeparture())) {
            throw ApiException.badRequest("Return time must be after departure time");
        }
        if (req.plannedReturn().isBefore(Instant.now())) {
            throw ApiException.badRequest("Return time is already in the past");
        }
        if (req.type() == PassType.SPECIAL && req.supportingDocFileId() == null) {
            throw ApiException.badRequest("A special pass needs a supporting document");
        }
        if (req.supportingDocFileId() != null && !fileRepo.existsById(req.supportingDocFileId())) {
            throw ApiException.badRequest("Supporting document was not found");
        }

        Outpass pass = new Outpass();
        pass.setStudent(profile.getUser());
        pass.setType(req.type());
        pass.setReason(req.reason().trim());
        pass.setPlannedDeparture(req.plannedDeparture());
        pass.setPlannedReturn(req.plannedReturn());
        pass.setSupportingDocFileId(req.supportingDocFileId());
        pass.setStatus(PassStatus.PENDING);
        pass.setWardenStatus(ApprovalStatus.PENDING);
        pass.setParentStatus(req.type().requiresParent() ? ApprovalStatus.PENDING : ApprovalStatus.NOT_REQUIRED);
        passRepo.save(pass);

        String message = profile.getUser().getName() + " requested a " + label(pass.getType()) + " pass";
        notifications.notifyWardens(message, pass.getId());
        if (req.type().requiresParent()) {
            notifications.notifyParentsOf(actor.id(), message + " and needs your approval", pass.getId());
        }
        return mapper.toDto(pass);
    }

    // ------------------------------------------------------------------ approve / reject

    @Transactional
    public Dtos.PassDto approve(Long passId, AuthUser actor) {
        return decide(passId, actor, true);
    }

    @Transactional
    public Dtos.PassDto reject(Long passId, AuthUser actor) {
        return decide(passId, actor, false);
    }

    private Dtos.PassDto decide(Long passId, AuthUser actor, boolean approve) {
        Outpass pass = find(passId);
        if (pass.getStatus() != PassStatus.PENDING) {
            throw ApiException.conflict("This pass is no longer pending");
        }
        Long studentId = pass.getStudent().getId();
        String by;

        if (actor.role() == Role.WARDEN) {
            if (pass.getWardenStatus() != ApprovalStatus.PENDING) {
                throw ApiException.conflict("Warden decision is already recorded");
            }
            if (approve) {
                assertNotBlacklisted(studentId);
            }
            pass.setWardenStatus(approve ? ApprovalStatus.APPROVED : ApprovalStatus.REJECTED);
            by = "the warden";
        } else if (actor.role() == Role.PARENT) {
            if (!linkRepo.existsByParentIdAndStudentId(actor.id(), studentId)) {
                throw ApiException.forbidden("You are not linked to this student");
            }
            if (pass.getParentStatus() != ApprovalStatus.PENDING) {
                throw ApiException.conflict("Parent decision is not needed or already recorded");
            }
            pass.setParentStatus(approve ? ApprovalStatus.APPROVED : ApprovalStatus.REJECTED);
            by = "your parent";
        } else {
            throw ApiException.forbidden("Only the warden or a parent can decide a pass");
        }

        stateMachine.applyApprovals(pass);

        String message = "Your " + label(pass.getType()) + " pass was " + (approve ? "approved" : "rejected") + " by " + by;
        if (pass.getStatus() == PassStatus.APPROVED) {
            message = "Your " + label(pass.getType()) + " pass is fully approved";
        }
        notifications.send(pass.getStudent(), message, pass.getId());
        return mapper.toDto(pass);
    }

    // ------------------------------------------------------------------ warden override

    @Transactional
    public Dtos.PassDto override(Long passId, AuthUser warden, String reason) {
        if (reason == null || reason.isBlank()) {
            throw ApiException.badRequest("A reason is required for an override");
        }
        Outpass pass = find(passId);
        if (pass.getStatus() != PassStatus.PENDING) {
            throw ApiException.conflict("This pass is no longer pending");
        }
        if (pass.getParentStatus() != ApprovalStatus.PENDING) {
            throw ApiException.conflict("Override only applies while the parent's approval is pending");
        }
        Long studentId = pass.getStudent().getId();
        // The override bypasses only the parent, never the blacklist.
        assertNotBlacklisted(studentId);

        pass.setParentStatus(ApprovalStatus.OVERRIDDEN);
        pass.setWardenStatus(ApprovalStatus.APPROVED);
        pass.setOverride(true);
        pass.setOverrideReason(reason.trim());
        stateMachine.applyApprovals(pass);

        OverrideAudit audit = new OverrideAudit();
        audit.setPassId(pass.getId());
        audit.setWarden(userRepo.getReferenceById(warden.id()));
        audit.setReason(reason.trim());
        auditRepo.save(audit);

        String studentName = pass.getStudent().getName();
        notifications.notifyParentsOf(studentId,
                "The warden approved " + studentName + "'s " + label(pass.getType())
                        + " pass without your response. Reason: " + reason.trim(), pass.getId());
        notifications.send(pass.getStudent(), "Your " + label(pass.getType()) + " pass is approved by the warden", pass.getId());
        return mapper.toDto(pass);
    }

    // ------------------------------------------------------------------ cancel

    @Transactional
    public Dtos.PassDto cancel(Long passId, AuthUser actor) {
        Outpass pass = find(passId);
        if (!pass.getStudent().getId().equals(actor.id())) {
            throw ApiException.forbidden("This is not your pass");
        }
        stateMachine.transition(pass, PassStatus.CANCELLED);
        notifications.notifyWardens(pass.getStudent().getName() + " cancelled a " + label(pass.getType()) + " pass", pass.getId());
        return mapper.toDto(pass);
    }

    // ------------------------------------------------------------------ queries

    @Transactional(readOnly = true)
    public List<Dtos.PassDto> mine(AuthUser actor) {
        return mapper.toDtos(passRepo.findByStudentIdOrderByCreatedAtDesc(actor.id()));
    }

    @Transactional(readOnly = true)
    public List<Dtos.PassDto> pending(AuthUser actor) {
        List<Outpass> passes = actor.role() == Role.WARDEN
                ? passRepo.findByStatusAndWardenStatusOrderByCreatedAtAsc(PassStatus.PENDING, ApprovalStatus.PENDING)
                : passRepo.findPendingForParent(actor.id(), PassStatus.PENDING, ApprovalStatus.PENDING);
        return mapper.toDtos(passes);
    }

    @Transactional(readOnly = true)
    public List<Dtos.PassDto> forParent(AuthUser actor) {
        return mapper.toDtos(passRepo.findAllForParent(actor.id()));
    }

    @Transactional(readOnly = true)
    public List<Dtos.PassDto> all(PassStatus status) {
        List<Outpass> passes = status == null
                ? passRepo.findTop100ByOrderByCreatedAtDesc()
                : passRepo.findTop100ByStatusOrderByCreatedAtDesc(status);
        return mapper.toDtos(passes);
    }

    // ------------------------------------------------------------------ helpers

    private Outpass find(Long id) {
        return passRepo.findById(id).orElseThrow(() -> ApiException.notFound("Pass not found"));
    }

    private void assertNotBlacklisted(Long studentUserId) {
        StudentProfile profile = profileRepo.findByUserId(studentUserId)
                .orElseThrow(() -> ApiException.notFound("Student profile not found"));
        assertNotBlacklisted(profile);
    }

    private void assertNotBlacklisted(StudentProfile profile) {
        if (profile.isBlacklisted()) {
            throw ApiException.forbidden("This student is blacklisted"
                    + (profile.getBlacklistReason() != null ? ": " + profile.getBlacklistReason() : ""));
        }
    }

    private static String label(PassType type) {
        return type.name().toLowerCase();
    }
}
