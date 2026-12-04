package com.rental.service;

import com.rental.domain.Car;
import com.rental.domain.CarType;
import com.rental.domain.CustomerData;
import com.rental.domain.Reservation;
import com.rental.domain.TimeRange;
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
import com.rental.web.dto.CreateReservationRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CarRentalFacadeTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 10, 10, 0);

    @Mock
    private CheckAvailabilityQueryHandler checkAvailabilityQueryHandler;
    @Mock
    private ActivePromotionsQueryHandler activePromotionsQueryHandler;
    @Mock
    private ReserveCarCommandHandler reserveCarCommandHandler;
    @Mock
    private CancelReservationCommandHandler cancelReservationCommandHandler;
    @Mock
    private AllReservationsQueryHandler allReservationsQueryHandler;
    @Mock
    private PricingService pricingService;

    private CarRentalFacade facade;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        facade = new CarRentalFacade(
                checkAvailabilityQueryHandler,
                activePromotionsQueryHandler,
                reserveCarCommandHandler,
                cancelReservationCommandHandler,
                allReservationsQueryHandler,
                pricingService,
                fixedClock
        );
        ReflectionTestUtils.setField(facade, "availabilityValiditySeconds", 300L);
    }

    private Car sedan() {
        var car = new Car("SEDAN-01", CarType.SEDAN, "Toyota Camry", new BigDecimal("50.00"));
        ReflectionTestUtils.setField(car, "id", 1L);
        return car;
    }

    @Nested
    @DisplayName("checkAvailability")
    class CheckAvailability {

        @Test
        void combinesAvailableCarsWithTheirPricingAndPromotions() {
            var car = sedan();
            when(checkAvailabilityQueryHandler.handle(new CheckAvailabilityQuery(CarType.SEDAN, NOW, 3)))
                    .thenReturn(List.of(car));
            when(pricingService.calculateQuote(car.getDailyRate(), 3))
                    .thenReturn(new PricingService.PriceQuote(new BigDecimal("135.00"), 10));
            when(activePromotionsQueryHandler.handle(any())).thenReturn(Map.of());

            var response = facade.checkAvailability(CarType.SEDAN, NOW, 3);

            assertThat(response.carType()).isEqualTo(CarType.SEDAN);
            assertThat(response.startDateTime()).isEqualTo(NOW);
            assertThat(response.endDateTime()).isEqualTo(NOW.plusDays(3));
            assertThat(response.availableCount()).isEqualTo(1);
            assertThat(response.availableCars()).hasSize(1);
            assertThat(response.availableCars().get(0).totalPrice()).isEqualByComparingTo("135.00");
            assertThat(response.validUntil()).isEqualTo(NOW.plusSeconds(300));
        }
    }

    @Nested
    @DisplayName("createReservation")
    class CreateReservation {

        @Test
        void mapsTheRequestIntoAReserveCarCommandAndReturnsTheCreatedReservation() {
            var additionId = UUID.randomUUID();
            var request = new CreateReservationRequest(
                    UUID.randomUUID(),
                    List.of(additionId),
                    NOW,
                    3,
                    new CreateReservationRequest.CustomerRequest(
                            "jane.doe@example.com", "Jane", "Doe", "USA", "+1-202-555-0176"
                    )
            );
            var createdReservation = new Reservation(sedan(), "public-profile", List.of(),
                    new CustomerData("jane.doe@example.com", "Jane", "Doe", "USA", "+1-202-555-0176"),
                    TimeRange.ofDays(NOW, 3), new BigDecimal("135.00"));
            when(reserveCarCommandHandler.handle(any())).thenReturn(createdReservation);

            var response = facade.createReservation(request);

            ArgumentCaptor<ReserveCarCommand> commandCaptor = ArgumentCaptor.forClass(ReserveCarCommand.class);
            verify(reserveCarCommandHandler).handle(commandCaptor.capture());
            var command = commandCaptor.getValue();

            assertThat(command.carUuid()).isEqualTo(request.carUuid());
            assertThat(command.additionIds()).containsExactly(additionId);
            assertThat(command.startDateTime()).isEqualTo(NOW);
            assertThat(command.days()).isEqualTo(3);
            assertThat(command.customerData().getEmail()).isEqualTo("jane.doe@example.com");

            assertThat(response.reservationId()).isEqualTo(createdReservation.getUuid());
        }
    }

    @Nested
    @DisplayName("cancelReservation")
    class CancelReservation {

        @Test
        void delegatesToTheCancelCommandHandlerAndMapsTheResponse() {
            var active = new Reservation(sedan(), "public-profile", List.of(),
                    new CustomerData("jane.doe@example.com", "Jane", "Doe", "USA", "+1-202-555-0176"),
                    TimeRange.ofDays(NOW, 3), new BigDecimal("135.00"));
            var cancelled = Reservation.cancellationEventOf(active);
            when(cancelReservationCommandHandler.handle(new CancelReservationCommand(active.getUuid())))
                    .thenReturn(cancelled);

            var response = facade.cancelReservation(active.getUuid());

            assertThat(response.reservationId()).isEqualTo(active.getUuid());
            assertThat(response.status()).isEqualTo(cancelled.getStatus());
        }
    }

    @Nested
    @DisplayName("getAllReservations")
    class GetAllReservations {

        @Test
        void delegatesToTheAllReservationsQueryHandler() {
            var reservations = List.of(new Reservation(sedan(), "public-profile", List.of(),
                    new CustomerData("jane.doe@example.com", "Jane", "Doe", "USA", "+1-202-555-0176"),
                    TimeRange.ofDays(NOW, 3), new BigDecimal("135.00")));
            when(allReservationsQueryHandler.handle(new AllReservationsQuery())).thenReturn(reservations);

            assertThat(facade.getAllReservations()).isSameAs(reservations);
        }
    }
}
