package com.rental.service.query;

import com.rental.cqrs.QueryHandler;
import com.rental.domain.Reservation;
import com.rental.repository.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AllReservationsQueryHandler implements QueryHandler<AllReservationsQuery, List<Reservation>> {

    private final ReservationRepository reservationRepository;

    public AllReservationsQueryHandler(ReservationRepository reservationRepository) {
        this.reservationRepository = reservationRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Reservation> handle(AllReservationsQuery query) {
        return reservationRepository.findAllWithCar();
    }
}
