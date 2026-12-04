package com.rental.service.command;

import com.rental.cache.AvailabilityCache;
import com.rental.cqrs.CommandHandler;
import com.rental.domain.Reservation;
import com.rental.exception.InvalidReservationException;
import com.rental.exception.ReservationNotFoundException;
import com.rental.outbox.OutboxEventPublisher;
import com.rental.outbox.event.ReservationCancelledEvent;
import com.rental.repository.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CancelReservationCommandHandler implements CommandHandler<CancelReservationCommand, Reservation> {

    private final ReservationRepository reservationRepository;
    private final OutboxEventPublisher outboxEventPublisher;
    private final AvailabilityCache availabilityCache;

    public CancelReservationCommandHandler(
            ReservationRepository reservationRepository,
            OutboxEventPublisher outboxEventPublisher,
            AvailabilityCache availabilityCache
    ) {
        this.reservationRepository = reservationRepository;
        this.outboxEventPublisher = outboxEventPublisher;
        this.availabilityCache = availabilityCache;
    }

    @Override
    @Transactional
    public Reservation handle(CancelReservationCommand command) {
        var reservation = reservationRepository.findByUuid(command.reservationUuid())
                .orElseThrow(() -> new ReservationNotFoundException(command.reservationUuid()));

        if (!reservation.isActive()) {
            throw new InvalidReservationException("Reservation " + command.reservationUuid() + " is already cancelled");
        }

        var cancellationEvent = Reservation.cancellationEventOf(reservation);
        var saved = reservationRepository.save(cancellationEvent);

        availabilityCache.evict(saved.getCar().getType());

        outboxEventPublisher.publish(
                "Reservation",
                saved.getUuid().toString(),
                "ReservationCancelled",
                new ReservationCancelledEvent(saved.getUuid(), saved.getCar().getUuid())
        );

        return saved;
    }
}
