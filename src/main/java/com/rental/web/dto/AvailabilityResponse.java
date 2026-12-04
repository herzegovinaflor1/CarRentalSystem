package com.rental.web.dto;

import com.rental.domain.CarType;

import java.time.LocalDateTime;
import java.util.List;

public record AvailabilityResponse(
        CarType carType,
        LocalDateTime startDateTime,
        LocalDateTime endDateTime,
        int availableCount,
        List<AvailableCarResponse> availableCars,
        LocalDateTime validUntil
) {
}
