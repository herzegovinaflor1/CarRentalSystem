package com.rental.outbox.event;

import com.rental.domain.CarType;

import java.time.LocalDateTime;

public record CarAvailabilityCheckedEvent(
        CarType carType,
        LocalDateTime startDateTime,
        LocalDateTime endDateTime,
        int availableCount
) {
}
