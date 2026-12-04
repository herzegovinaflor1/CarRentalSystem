package com.rental.service.command;

import com.rental.cqrs.Command;
import com.rental.domain.CustomerData;
import com.rental.domain.Reservation;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ReserveCarCommand(
        UUID carUuid,
        List<UUID> additionIds,
        LocalDateTime startDateTime,
        int days,
        CustomerData customerData
) implements Command<Reservation> {
}
