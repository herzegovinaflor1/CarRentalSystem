package com.rental.domain;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Immutable snapshot of a {@link CarAdditional} as agreed at booking time. Reservations
 * store these (serialized as JSON) instead of referencing the live entity so that later
 * changes to a car's additionals (price, description, removal) never alter what was agreed.
 */
public record ReservationAddition(UUID uuid, String key, String value, BigDecimal price) {

    static ReservationAddition snapshotOf(CarAdditional additional) {
        return new ReservationAddition(additional.getUuid(), additional.getKey(), additional.getValue(), additional.getPrice());
    }
}
