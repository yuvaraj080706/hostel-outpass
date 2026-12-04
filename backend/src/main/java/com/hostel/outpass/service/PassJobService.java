package com.hostel.outpass.service;

import com.hostel.outpass.entity.Outpass;
import com.hostel.outpass.entity.PassStatus;
import com.hostel.outpass.repository.OutpassRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** One transaction per pass, so a conflict on one pass never blocks the others. */
@Service
@RequiredArgsConstructor
public class PassJobService {

    private final OutpassRepository passRepo;
    private final PassStateMachine stateMachine;
    private final NotificationService notifications;

    @Transactional
    public void markOverdue(Long passId, Instant now) {
        Outpass pass = passRepo.findById(passId).orElse(null);
        // Re-check inside the transaction: the student may have returned since the query ran.
        if (pass == null || pass.getStatus() != PassStatus.OUT || !pass.getPlannedReturn().isBefore(now)) {
            return;
        }
        stateMachine.transition(pass, PassStatus.OVERDUE);

        String message = pass.getStudent().getName() + " has not returned by the planned time";
        notifications.notifyWardens(message, pass.getId());
        notifications.notifyParentsOf(pass.getStudent().getId(), message, pass.getId());
    }

    @Transactional
    public void markExpired(Long passId, Instant cutoff) {
        Outpass pass = passRepo.findById(passId).orElse(null);
        if (pass == null || pass.getStatus() != PassStatus.APPROVED || !pass.getPlannedDeparture().isBefore(cutoff)) {
            return;
        }
        stateMachine.transition(pass, PassStatus.EXPIRED);

        String message = pass.getStudent().getName() + "'s " + pass.getType().name().toLowerCase()
                + " pass expired because it was never used";
        notifications.notifyWardens(message, pass.getId());
        if (pass.getType().requiresParent()) {
            notifications.notifyParentsOf(pass.getStudent().getId(), message, pass.getId());
        }
        notifications.send(pass.getStudent(), "Your " + pass.getType().name().toLowerCase()
                + " pass expired because it was not used", pass.getId());
    }
}
