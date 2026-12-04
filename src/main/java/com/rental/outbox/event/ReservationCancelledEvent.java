package com.rental.outbox.event;

import java.util.UUID;

public record ReservationCancelledEvent(
        UUID reservationUuid,
        UUID carUuid
) {
}
