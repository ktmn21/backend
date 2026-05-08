package com.naryndrive.scheduler;

import com.naryndrive.repository.ActiveTaskRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class TaskExpiryScheduler {

    private final ActiveTaskRepository taskRepository;

    /**
     * Runs every 5 minutes. Expires PENDING tasks whose expires_at has passed.
     * Keeps the Driver Radar clean from stale requests.
     */
    @Scheduled(fixedRateString = "${app.task.expiry-check-ms:300000}")
    @Transactional
    public void expireOverdueTasks() {
        int count = taskRepository.expireOverdueTasks(LocalDateTime.now());
        if (count > 0) {
            log.info("Expired {} overdue task(s)", count);
        }
    }
}
