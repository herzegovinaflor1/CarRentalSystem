package com.rental.service.command;

import com.rental.cache.AvailabilityCache;
import com.rental.cqrs.CommandHandler;
import com.rental.domain.Car;
import com.rental.domain.CarAdditional;
import com.rental.domain.Reservation;
import com.rental.domain.ReservationStatus;
import com.rental.domain.TimeRange;
import com.rental.exception.InvalidReservationException;
import com.rental.exception.NoCarsAvailableException;
import com.rental.outbox.OutboxEventPublisher;
import com.rental.outbox.event.ReservationCreatedEvent;
import com.rental.repository.CarRepository;
import com.rental.repository.ReservationRepository;
import com.rental.service.PricingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ReserveCarCommandHandler implements CommandHandler<ReserveCarCommand, Reservation> {

    private static final String PUBLIC_CUSTOMER_ID = "public-profile";

    private final CarRepository carRepository;
    private final ReservationRepository reservationRepository;
    private final OutboxEventPublisher outboxEventPublisher;
    private final AvailabilityCache availabilityCache;
    private final PricingService pricingService;
    private final Clock clock;

    public ReserveCarCommandHandler(
            CarRepository carRepository,
            ReservationRepository reservationRepository,
            OutboxEventPublisher outboxEventPublisher,
            AvailabilityCache availabilityCache,
            PricingService pricingService,
            Clock clock
    ) {
        this.carRepository = carRepository;
        this.reservationRepository = reservationRepository;
        this.outboxEventPublisher = outboxEventPublisher;
        this.availabilityCache = availabilityCache;
        this.pricingService = pricingService;
        this.clock = clock;
    }

    @Override
    @Transactional
    public Reservation handle(ReserveCarCommand command) {
        var now = LocalDateTime.now(clock);
        if (command.startDateTime().isBefore(now)) {
            throw new InvalidReservationException("Cannot create reservation in the past");
        }

        var requestedRange = TimeRange.ofDays(command.startDateTime(), command.days());

        var car = carRepository.findByUuidForReservation(command.carUuid())
                .orElseThrow(() -> new NoCarsAvailableException(command.carUuid(), requestedRange));

        boolean busy = !reservationRepository
                .findOverlappingReservationsForCar(
                        car.getId(),
                        ReservationStatus.ACTIVE,
                        requestedRange.getStart(),
                        requestedRange.getEnd()
                )
                .isEmpty();
        if (busy) {
            throw new NoCarsAvailableException(command.carUuid(), requestedRange);
        }

        var additions = resolveAdditions(car, command.additionIds());
        var carPrice = pricingService.calculateQuote(car.getDailyRate(), command.days()).totalPrice();

        var reservation = new Reservation(car, PUBLIC_CUSTOMER_ID, additions, command.customerData(), requestedRange, carPrice);
        var saved = reservationRepository.save(reservation);

        availabilityCache.evict(car.getType());

        outboxEventPublisher.publish(
                "Reservation",
                saved.getUuid().toString(),
                "ReservationCreated",
                new ReservationCreatedEvent(
                        saved.getUuid(),
                        car.getUuid(),
                        command.customerData().getEmail(),
                        requestedRange.getStart(),
                        requestedRange.getEnd()
                )
        );

        return saved;
    }

    private List<CarAdditional> resolveAdditions(Car car, List<UUID> additionIds) {
        if (additionIds == null || additionIds.isEmpty()) {
            return List.of();
        }
        var byUuid = car.getAdditionals().stream()
                .collect(Collectors.toMap(CarAdditional::getUuid, Function.identity()));
        return additionIds.stream()
                .map(id -> {
                    var additional = byUuid.get(id);
                    if (additional == null) {
                        throw new InvalidReservationException("Addition " + id + " is not available for this car");
                    }
                    return additional;
                })
                .toList();
    }
}
