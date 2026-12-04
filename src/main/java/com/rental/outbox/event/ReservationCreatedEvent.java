package com.rental.outbox.event;

import java.time.LocalDateTime;
import java.util.UUID;

public record ReservationCreatedEvent(
        UUID reservationUuid,
        UUID carUuid,
        String customerEmail,
        LocalDateTime startDateTime,
        LocalDateTime endDateTime
) {
}
