package com.medtrack.notification.scheduler;

import com.medtrack.notification.service.ExpiryCheckerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DailyExpiryJob {

    private final ExpiryCheckerService expiryCheckerService;

    @Scheduled(cron = "${notification.expiry-job.cron:*/10 * * * * *}")
    public void runJob() {
        log.info("Triggered DailyExpiryJob scheduled task...");
        expiryCheckerService.checkForExpiryAndLowStock();
    }
}
