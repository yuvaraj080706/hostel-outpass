package com.hostel.outpass.service;

import com.hostel.outpass.entity.ApprovalStatus;
import com.hostel.outpass.entity.Outpass;
import com.hostel.outpass.entity.PassStatus;
import com.hostel.outpass.exception.ApiException;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * The only place that decides which status moves are legal.
 * Controllers, services and scheduled jobs all go through here.
 */
@Component
public class PassStateMachine {

    private static final Map<PassStatus, Set<PassStatus>> ALLOWED = new EnumMap<>(PassStatus.class);

    static {
        ALLOWED.put(PassStatus.PENDING,
                EnumSet.of(PassStatus.APPROVED, PassStatus.REJECTED, PassStatus.CANCELLED));
        ALLOWED.put(PassStatus.APPROVED,
                EnumSet.of(PassStatus.OUT, PassStatus.EXPIRED, PassStatus.CANCELLED));
        ALLOWED.put(PassStatus.OUT,
                EnumSet.of(PassStatus.RETURNED, PassStatus.OVERDUE));
        ALLOWED.put(PassStatus.OVERDUE,
                EnumSet.of(PassStatus.RETURNED_LATE));
        // REJECTED, CANCELLED, EXPIRED, RETURNED and RETURNED_LATE are final states.
    }

    public void transition(Outpass pass, PassStatus target) {
        Set<PassStatus> allowed = ALLOWED.getOrDefault(pass.getStatus(), Set.of());
        if (!allowed.contains(target)) {
            throw ApiException.conflict("A pass that is " + pass.getStatus() + " cannot become " + target);
        }
        pass.setStatus(target);
    }

    /**
     * Looks at the parent and warden decisions and moves a PENDING pass forward:
     * any rejection rejects the pass; once nobody is still pending, the pass is approved.
     */
    public void applyApprovals(Outpass pass) {
        if (pass.getStatus() != PassStatus.PENDING) {
            return;
        }
        ApprovalStatus parent = pass.getParentStatus();
        ApprovalStatus warden = pass.getWardenStatus();

        if (parent == ApprovalStatus.REJECTED || warden == ApprovalStatus.REJECTED) {
            transition(pass, PassStatus.REJECTED);
        } else if (parent != ApprovalStatus.PENDING && warden != ApprovalStatus.PENDING) {
            transition(pass, PassStatus.APPROVED);
        }
    }
}
