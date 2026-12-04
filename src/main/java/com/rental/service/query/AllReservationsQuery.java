package com.rental.service.query;

import com.rental.cqrs.Query;
import com.rental.domain.Reservation;

import java.util.List;

public record AllReservationsQuery() implements Query<List<Reservation>> {
}
