package com.hostel.outpass.service;

import com.hostel.outpass.dto.Dtos;
import com.hostel.outpass.entity.Outpass;
import com.hostel.outpass.entity.PassStatus;
import com.hostel.outpass.entity.StudentProfile;
import com.hostel.outpass.entity.User;
import com.hostel.outpass.exception.ApiException;
import com.hostel.outpass.repository.OutpassRepository;
import com.hostel.outpass.repository.StudentProfileRepository;
import com.hostel.outpass.repository.UserRepository;
import com.hostel.outpass.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GateService {

    private final OutpassRepository passRepo;
    private final StudentProfileRepository profileRepo;
    private final UserRepository userRepo;
    private final PassStateMachine stateMachine;
    private final NotificationService notifications;

    @Value("${app.gate.early-exit-minutes}")
    private long earlyExitMinutes;

    /** The guard types a register number; the server works out whether this is an exit or a return. */
    @Transactional(readOnly = true)
    public Dtos.GateLookupResponse lookup(String registerNumber) {
        StudentProfile profile = profileRepo.findByRegisterNumber(registerNumber.trim())
                .orElseThrow(() -> ApiException.notFound("No student with this register number"));

        List<Outpass> candidates = passRepo.findByStudentIdAndStatusIn(
                profile.getUser().getId(), List.of(PassStatus.OUT, PassStatus.OVERDUE, PassStatus.APPROVED));

        // A student who is already out takes priority; otherwise the earliest approved pass.
        Outpass pass = candidates.stream()
                .min(Comparator.comparingInt((Outpass o) -> o.getStatus() == PassStatus.APPROVED ? 1 : 0)
                        .thenComparing(Outpass::getPlannedDeparture))
                .orElseThrow(() -> ApiException.notFound("This student has no valid pass"));

        String action = pass.getStatus() == PassStatus.APPROVED ? "EXIT" : "RETURN";

        return new Dtos.GateLookupResponse(
                profile.getUser().getName(),
                profile.getRegisterNumber(),
                profile.getHostel(),
                profile.getRoom(),
                profile.getPhotoFileId(),
                profile.isBlacklisted(),
                profile.getBlacklistReason(),
                pass.getId(),
                pass.getType(),
                pass.getReason(),
                pass.getPlannedDeparture(),
                pass.getPlannedReturn(),
                pass.getStatus(),
                action);
    }

    @Transactional
    public Dtos.GateConfirmResponse confirm(Long passId, AuthUser guard) {
        Outpass pass = passRepo.findById(passId).orElseThrow(() -> ApiException.notFound("Pass not found"));
        User guardUser = userRepo.getReferenceById(guard.id());
        Instant now = Instant.now();
        String studentName = pass.getStudent().getName();

        if (pass.getStatus() == PassStatus.APPROVED) {
            return confirmExit(pass, guardUser, now);
        }
        if (pass.getStatus() == PassStatus.OUT || pass.getStatus() == PassStatus.OVERDUE) {
            return confirmReturn(pass, guardUser, now, studentName);
        }
        throw ApiException.conflict("A pass that is " + pass.getStatus() + " cannot be scanned");
    }

    private Dtos.GateConfirmResponse confirmExit(Outpass pass, User guard, Instant now) {
        StudentProfile profile = profileRepo.findByUserId(pass.getStudent().getId())
                .orElseThrow(() -> ApiException.notFound("Student profile not found"));
        if (profile.isBlacklisted()) {
            throw ApiException.forbidden("This student is blacklisted and cannot leave");
        }
        Instant earliest = pass.getPlannedDeparture().minus(earlyExitMinutes, ChronoUnit.MINUTES);
        if (now.isBefore(earliest)) {
            throw ApiException.badRequest("Too early. This pass allows exit from " + earliest
                    + " (" + earlyExitMinutes + " minutes before the planned departure)");
        }
        stateMachine.transition(pass, PassStatus.OUT);
        pass.setExitAt(now);
        pass.setExitGuard(guard);
        return new Dtos.GateConfirmResponse("EXIT", pass.getStatus(), now, "Exit recorded");
    }

    private Dtos.GateConfirmResponse confirmReturn(Outpass pass, User guard, Instant now, String studentName) {
        // The overdue job may not have run yet; catch up here so the status trail stays correct.
        if (pass.getStatus() == PassStatus.OUT && now.isAfter(pass.getPlannedReturn())) {
            stateMachine.transition(pass, PassStatus.OVERDUE);
        }
        boolean late = pass.getStatus() == PassStatus.OVERDUE;
        stateMachine.transition(pass, late ? PassStatus.RETURNED_LATE : PassStatus.RETURNED);
        pass.setReturnAt(now);
        pass.setReturnGuard(guard);

        if (late) {
            notifications.notifyWardens(studentName + " returned late", pass.getId());
        }
        return new Dtos.GateConfirmResponse("RETURN", pass.getStatus(), now,
                late ? "Late return recorded" : "Return recorded");
    }
}
