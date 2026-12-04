package com.rental.service.command;

import com.rental.cache.AvailabilityCache;
import com.rental.domain.Car;
import com.rental.domain.CarType;
import com.rental.domain.CustomerData;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReserveCarCommandHandlerTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 10, 10, 0);

    @Mock
    private CarRepository carRepository;
    @Mock
    private ReservationRepository reservationRepository;
    @Mock
    private OutboxEventPublisher outboxEventPublisher;
    @Mock
    private AvailabilityCache availabilityCache;
    @Mock
    private PricingService pricingService;

    private ReserveCarCommandHandler handler;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        handler = new ReserveCarCommandHandler(
                carRepository, reservationRepository, outboxEventPublisher, availabilityCache, pricingService, fixedClock
        );
    }

    private Car sedan() {
        return new Car("SEDAN-01", CarType.SEDAN, "Toyota Camry", new BigDecimal("50.00"));
    }

    private CustomerData customer() {
        return new CustomerData("jane.doe@example.com", "Jane", "Doe", "USA", "+1-202-555-0176");
    }

    private ReserveCarCommand commandFor(UUID carUuid, LocalDateTime start, int days, List<UUID> additionIds) {
        return new ReserveCarCommand(carUuid, additionIds, start, days, customer());
    }

    @Nested
    @DisplayName("input validation")
    class InputValidation {

        @Test
        void rejectsAReservationStartingInThePast() {
            var command = commandFor(UUID.randomUUID(), NOW.minusSeconds(1), 3, List.of());

            assertThatThrownBy(() -> handler.handle(command))
                    .isInstanceOf(InvalidReservationException.class)
                    .hasMessageContaining("past");

            verifyNoInteractions(carRepository, reservationRepository, outboxEventPublisher, availabilityCache);
        }

        @Test
        void acceptsAReservationStartingExactlyNow() {
            var car = sedan();
            when(carRepository.findByUuidForReservation(any())).thenReturn(Optional.of(car));
            when(reservationRepository.findOverlappingReservationsForCar(any(), eq(ReservationStatus.ACTIVE), any(), any()))
                    .thenReturn(List.of());
            when(pricingService.calculateQuote(any(), eq(3))).thenReturn(new PricingService.PriceQuote(new BigDecimal("135.00"), 10));
            when(reservationRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

            var command = commandFor(car.getUuid(), NOW, 3, List.of());

            assertThat(handler.handle(command)).isNotNull();
        }
    }

    @Nested
    @DisplayName("car availability")
    class CarAvailability {

        @Test
        void throwsWhenNoCarMatchesTheRequestedUuid() {
            var carUuid = UUID.randomUUID();
            when(carRepository.findByUuidForReservation(carUuid)).thenReturn(Optional.empty());

            var command = commandFor(carUuid, NOW, 3, List.of());

            assertThatThrownBy(() -> handler.handle(command))
                    .isInstanceOf(NoCarsAvailableException.class);

            verifyNoInteractions(reservationRepository, outboxEventPublisher, availabilityCache);
        }

        @Test
        void throwsWhenTheCarIsAlreadyBookedForOverlappingDates() {
            var car = sedan();
            when(carRepository.findByUuidForReservation(car.getUuid())).thenReturn(Optional.of(car));
            when(reservationRepository.findOverlappingReservationsForCar(any(), eq(ReservationStatus.ACTIVE), any(), any()))
                    .thenReturn(List.of(someExistingActiveReservation(car)));

            var command = commandFor(car.getUuid(), NOW, 3, List.of());

            assertThatThrownBy(() -> handler.handle(command))
                    .isInstanceOf(NoCarsAvailableException.class);

            verify(reservationRepository, never()).save(any());
            verifyNoInteractions(outboxEventPublisher, availabilityCache);
        }

        private Reservation someExistingActiveReservation(Car car) {
            return new Reservation(car, "public-profile", List.of(), customer(),
                    TimeRange.ofDays(NOW, 3), new BigDecimal("150.00"));
        }
    }

    @Nested
    @DisplayName("add-ons")
    class AddOns {

        @Test
        void rejectsAnAdditionThatIsNotOfferedByTheCar() {
            var car = sedan();
            when(carRepository.findByUuidForReservation(car.getUuid())).thenReturn(Optional.of(car));
            when(reservationRepository.findOverlappingReservationsForCar(any(), eq(ReservationStatus.ACTIVE), any(), any()))
                    .thenReturn(List.of());

            var command = commandFor(car.getUuid(), NOW, 3, List.of(UUID.randomUUID()));

            assertThatThrownBy(() -> handler.handle(command))
                    .isInstanceOf(InvalidReservationException.class)
                    .hasMessageContaining("not available for this car");

            verify(reservationRepository, never()).save(any());
        }

        @Test
        void resolvesRequestedAdditionsThatTheCarOffers() {
            var car = sedan();
            car.addAdditional("gps", "GPS navigation", new BigDecimal("10.00"));
            var gpsUuid = car.getAdditionals().get(0).getUuid();

            when(carRepository.findByUuidForReservation(car.getUuid())).thenReturn(Optional.of(car));
            when(reservationRepository.findOverlappingReservationsForCar(any(), eq(ReservationStatus.ACTIVE), any(), any()))
                    .thenReturn(List.of());
            when(pricingService.calculateQuote(any(), eq(3))).thenReturn(new PricingService.PriceQuote(new BigDecimal("135.00"), 10));
            when(reservationRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

            var command = commandFor(car.getUuid(), NOW, 3, List.of(gpsUuid));
            var reservation = handler.handle(command);

            assertThat(reservation.getAdditions()).hasSize(1);
            assertThat(reservation.getAdditionsPrice()).isEqualByComparingTo("10.00");
            assertThat(reservation.getTotalPrice()).isEqualByComparingTo("145.00");
        }
    }

    @Nested
    @DisplayName("happy path")
    class HappyPath {

        private Car car;
        private ReserveCarCommand command;

        @BeforeEach
        void arrangeAvailableCar() {
            car = sedan();
            command = commandFor(car.getUuid(), NOW, 3, List.of());

            when(carRepository.findByUuidForReservation(car.getUuid())).thenReturn(Optional.of(car));
            when(reservationRepository.findOverlappingReservationsForCar(any(), eq(ReservationStatus.ACTIVE), any(), any()))
                    .thenReturn(List.of());
            when(pricingService.calculateQuote(car.getDailyRate(), 3))
                    .thenReturn(new PricingService.PriceQuote(new BigDecimal("135.00"), 10));
            when(reservationRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        }

        @Test
        void createsAnActiveReservationPricedByThePricingService() {
            var reservation = handler.handle(command);

            assertThat(reservation.isActive()).isTrue();
            assertThat(reservation.getCar()).isSameAs(car);
            assertThat(reservation.getCarPrice()).isEqualByComparingTo("135.00");
            assertThat(reservation.getTimeRange().getStart()).isEqualTo(NOW);
            assertThat(reservation.getTimeRange().getEnd()).isEqualTo(NOW.plusDays(3));
        }

        @Test
        void evictsTheAvailabilityCacheForTheCarType() {
            handler.handle(command);

            verify(availabilityCache).evict(CarType.SEDAN);
        }

        @Test
        void publishesAReservationCreatedOutboxEventMatchingTheSavedReservation() {
            var reservation = handler.handle(command);

            ArgumentCaptor<Object> payloadCaptor = ArgumentCaptor.forClass(Object.class);
            verify(outboxEventPublisher).publish(eq("Reservation"), eq(reservation.getUuid().toString()), eq("ReservationCreated"), payloadCaptor.capture());

            var event = (ReservationCreatedEvent) payloadCaptor.getValue();
            assertThat(event.reservationUuid()).isEqualTo(reservation.getUuid());
            assertThat(event.carUuid()).isEqualTo(car.getUuid());
            assertThat(event.customerEmail()).isEqualTo("jane.doe@example.com");
            assertThat(event.startDateTime()).isEqualTo(NOW);
            assertThat(event.endDateTime()).isEqualTo(NOW.plusDays(3));
        }
    }
}
