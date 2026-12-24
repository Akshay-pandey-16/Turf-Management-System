package com.turf_management.turf_service.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.turf_management.turf_service.service.TurfService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ExpiredSlotHoldScheduler {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    ExpiredSlotHoldScheduler.class
            );

    private final TurfService turfService;

    @Scheduled(
            fixedDelayString =
                    "${slot.hold.cleanup.interval-ms:30000}"
    )
    public void releaseExpiredHolds() {

        int releasedCount =
                turfService.releaseExpiredHolds();

        if (releasedCount > 0) {
            LOGGER.info(
                    "Released expired slot holds count={}",
                    releasedCount
            );
        }
    }
}
