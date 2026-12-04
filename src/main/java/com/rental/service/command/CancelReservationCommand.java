package com.rental.service.command;

import com.rental.cqrs.Command;
import com.rental.domain.Reservation;

import java.util.UUID;

public record CancelReservationCommand(UUID reservationUuid) implements Command<Reservation> {
}
