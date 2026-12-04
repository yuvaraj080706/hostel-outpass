package com.hostel.outpass.scheduler;

import com.hostel.outpass.entity.Outpass;
import com.hostel.outpass.entity.PassStatus;
import com.hostel.outpass.repository.OutpassRepository;
import com.hostel.outpass.service.PassJobService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/** Two scheduled jobs, both run every 20 minutes and are safe to run twice. */
@Component
@RequiredArgsConstructor
@Slf4j
public class PassJobs {

    private final OutpassRepository passRepo;
    private final PassJobService jobService;

    @Value("${app.pass.expiry-hours}")
    private long expiryHours;

    /** Passes that are OUT past their return time become OVERDUE; warden and parent are alerted. */
    @Scheduled(fixedRateString = "${app.jobs.interval-ms}", initialDelayString = "${app.jobs.initial-delay-ms}")
    public void overdueCheck() {
        Instant now = Instant.now();
        for (Outpass pass : passRepo.findByStatusAndPlannedReturnBefore(PassStatus.OUT, now)) {
            try {
                jobService.markOverdue(pass.getId(), now);
            } catch (Exception e) {
                log.warn("Overdue check skipped pass {}: {}", pass.getId(), e.getMessage());
            }
        }
    }

    /** APPROVED passes more than 24 hours past the planned departure become EXPIRED. */
    @Scheduled(fixedRateString = "${app.jobs.interval-ms}", initialDelayString = "${app.jobs.initial-delay-ms}")
    public void expiryCheck() {
        Instant cutoff = Instant.now().minus(Duration.ofHours(expiryHours));
        for (Outpass pass : passRepo.findByStatusAndPlannedDepartureBefore(PassStatus.APPROVED, cutoff)) {
            try {
                jobService.markExpired(pass.getId(), cutoff);
            } catch (Exception e) {
                log.warn("Expiry check skipped pass {}: {}", pass.getId(), e.getMessage());
            }
        }
    }
}
