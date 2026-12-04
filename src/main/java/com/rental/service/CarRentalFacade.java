package com.rental.service;

import com.rental.domain.CarType;
import com.rental.domain.CustomerData;
import com.rental.domain.Reservation;
import com.rental.service.command.CancelReservationCommand;
import com.rental.service.command.CancelReservationCommandHandler;
import com.rental.service.command.ReserveCarCommand;
import com.rental.service.command.ReserveCarCommandHandler;
import com.rental.service.query.ActivePromotionsQuery;
import com.rental.service.query.ActivePromotionsQueryHandler;
import com.rental.service.query.AllReservationsQuery;
import com.rental.service.query.AllReservationsQueryHandler;
import com.rental.service.query.CheckAvailabilityQuery;
import com.rental.service.query.CheckAvailabilityQueryHandler;
import com.rental.web.dto.AvailabilityResponse;
import com.rental.web.dto.AvailableCarResponse;
import com.rental.web.dto.CreateReservationRequest;
import com.rental.web.dto.ReservationResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class CarRentalFacade {

    private final CheckAvailabilityQueryHandler checkAvailabilityQueryHandler;
    private final ActivePromotionsQueryHandler activePromotionsQueryHandler;
    private final ReserveCarCommandHandler reserveCarCommandHandler;
    private final CancelReservationCommandHandler cancelReservationCommandHandler;
    private final AllReservationsQueryHandler allReservationsQueryHandler;
    private final PricingService pricingService;
    private final Clock clock;

    @Value("${app.availability.validity-seconds:30}")
    private long availabilityValiditySeconds;

    public CarRentalFacade(
            CheckAvailabilityQueryHandler checkAvailabilityQueryHandler,
            ActivePromotionsQueryHandler activePromotionsQueryHandler,
            ReserveCarCommandHandler reserveCarCommandHandler,
            CancelReservationCommandHandler cancelReservationCommandHandler,
            AllReservationsQueryHandler allReservationsQueryHandler,
            PricingService pricingService,
            Clock clock
    ) {
        this.checkAvailabilityQueryHandler = checkAvailabilityQueryHandler;
        this.activePromotionsQueryHandler = activePromotionsQueryHandler;
        this.reserveCarCommandHandler = reserveCarCommandHandler;
        this.cancelReservationCommandHandler = cancelReservationCommandHandler;
        this.allReservationsQueryHandler = allReservationsQueryHandler;
        this.pricingService = pricingService;
        this.clock = clock;
    }

    public AvailabilityResponse checkAvailability(CarType carType, LocalDateTime startDateTime, int days) {
        var availableCars = checkAvailabilityQueryHandler.handle(new CheckAvailabilityQuery(carType, startDateTime, days));
        var promotionsByCarId = activePromotionsQueryHandler.handle(new ActivePromotionsQuery(availableCars));

        var carDtos = availableCars.stream()
                .map(car -> AvailableCarResponse.from(
                        car,
                        pricingService.calculateQuote(car.getDailyRate(), days),
                        promotionsByCarId.get(car.getId())
                ))
                .toList();

        return new AvailabilityResponse(
                carType,
                startDateTime,
                startDateTime.plusDays(days),
                carDtos.size(),
                carDtos,
                LocalDateTime.now(clock).plusSeconds(availabilityValiditySeconds)
        );
    }

    public ReservationResponse createReservation(CreateReservationRequest request) {
        var customer = request.customer();
        var customerData = new CustomerData(
                customer.email(),
                customer.name(),
                customer.surname(),
                customer.country(),
                customer.phoneNumber()
        );

        var reservation = reserveCarCommandHandler.handle(new ReserveCarCommand(
                request.carUuid(),
                request.additionIds(),
                request.startDateTime(),
                request.days(),
                customerData
        ));
        return ReservationResponse.from(reservation);
    }

    public List<Reservation> getAllReservations() {
        return allReservationsQueryHandler.handle(new AllReservationsQuery());
    }

    public ReservationResponse cancelReservation(UUID reservationUuid) {
        var cancelled = cancelReservationCommandHandler.handle(new CancelReservationCommand(reservationUuid));
        return ReservationResponse.from(cancelled);
    }
}
