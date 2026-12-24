package com.turf_management.booking_service.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "booking.hold")
public class BookingProperties {

    /**
     * Duration for which a slot remains held while payment
     * is pending.
     *
     * Configured through:
     * booking.hold.duration-seconds=120
     */
    private long durationSeconds = 120;
}