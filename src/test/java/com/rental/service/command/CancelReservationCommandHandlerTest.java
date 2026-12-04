package com.rental.service.command;

import com.rental.cache.AvailabilityCache;
import com.rental.domain.Car;
import com.rental.domain.CarType;
import com.rental.domain.CustomerData;
import com.rental.domain.Reservation;
import com.rental.domain.ReservationStatus;
import com.rental.domain.TimeRange;
import com.rental.exception.InvalidReservationException;
import com.rental.exception.ReservationNotFoundException;
import com.rental.outbox.OutboxEventPublisher;
import com.rental.outbox.event.ReservationCancelledEvent;
import com.rental.repository.ReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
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
class CancelReservationCommandHandlerTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 1, 10, 10, 0);

    @Mock
    private ReservationRepository reservationRepository;
    @Mock
    private OutboxEventPublisher outboxEventPublisher;
    @Mock
    private AvailabilityCache availabilityCache;

    private CancelReservationCommandHandler handler;

    @BeforeEach
    void setUp() {
        handler = new CancelReservationCommandHandler(reservationRepository, outboxEventPublisher, availabilityCache);
    }

    private Reservation activeReservation() {
        var car = new Car("SEDAN-01", CarType.SEDAN, "Toyota Camry", new BigDecimal("50.00"));
        var customer = new CustomerData("jane.doe@example.com", "Jane", "Doe", "USA", "+1-202-555-0176");
        return new Reservation(car, "public-profile", List.of(), customer, TimeRange.ofDays(START, 3), new BigDecimal("150.00"));
    }

    @Nested
    @DisplayName("validation")
    class Validation {

        @Test
        void throwsWhenNoReservationMatchesTheGivenUuid() {
            var uuid = UUID.randomUUID();
            when(reservationRepository.findByUuid(uuid)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> handler.handle(new CancelReservationCommand(uuid)))
                    .isInstanceOf(ReservationNotFoundException.class);

            verify(reservationRepository, never()).save(any());
            verifyNoInteractions(outboxEventPublisher, availabilityCache);
        }

        @Test
        void throwsWhenTheReservationIsAlreadyCancelled() {
            var active = activeReservation();
            var alreadyCancelled = Reservation.cancellationEventOf(active);
            when(reservationRepository.findByUuid(active.getUuid())).thenReturn(Optional.of(alreadyCancelled));

            assertThatThrownBy(() -> handler.handle(new CancelReservationCommand(active.getUuid())))
                    .isInstanceOf(InvalidReservationException.class)
                    .hasMessageContaining("already cancelled");

            verify(reservationRepository, never()).save(any());
            verifyNoInteractions(outboxEventPublisher, availabilityCache);
        }
    }

    @Nested
    @DisplayName("event-sourced cancellation")
    class EventSourcedCancellation {

        private Reservation active;

        @BeforeEach
        void arrangeActiveReservation() {
            active = activeReservation();
            when(reservationRepository.findByUuid(active.getUuid())).thenReturn(Optional.of(active));
            when(reservationRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        }

        @Test
        void appendsANewCancelledRecordInsteadOfMutatingTheOriginal() {
            var result = handler.handle(new CancelReservationCommand(active.getUuid()));

            assertThat(result).isNotSameAs(active);
            assertThat(result.getStatus()).isEqualTo(ReservationStatus.CANCELLED);
            assertThat(result.getUuid()).isEqualTo(active.getUuid());
            assertThat(active.getStatus())
                    .as("the original reservation record must never be mutated")
                    .isEqualTo(ReservationStatus.ACTIVE);
        }

        @Test
        void carriesOverTheOriginalReservationDataOntoTheCancellationRecord() {
            var result = handler.handle(new CancelReservationCommand(active.getUuid()));

            assertThat(result.getCar()).isSameAs(active.getCar());
            assertThat(result.getTimeRange()).isEqualTo(active.getTimeRange());
            assertThat(result.getTotalPrice()).isEqualByComparingTo(active.getTotalPrice());
        }

        @Test
        void persistsTheCancellationRecordViaSave() {
            var result = handler.handle(new CancelReservationCommand(active.getUuid()));

            ArgumentCaptor<Reservation> savedCaptor = ArgumentCaptor.forClass(Reservation.class);
            verify(reservationRepository).save(savedCaptor.capture());
            assertThat(savedCaptor.getValue()).isSameAs(result);
        }

        @Test
        void evictsTheAvailabilityCacheForTheCarType() {
            handler.handle(new CancelReservationCommand(active.getUuid()));

            verify(availabilityCache).evict(CarType.SEDAN);
        }

        @Test
        void publishesAReservationCancelledOutboxEvent() {
            var result = handler.handle(new CancelReservationCommand(active.getUuid()));

            ArgumentCaptor<Object> payloadCaptor = ArgumentCaptor.forClass(Object.class);
            verify(outboxEventPublisher).publish(eq("Reservation"), eq(result.getUuid().toString()), eq("ReservationCancelled"), payloadCaptor.capture());

            var event = (ReservationCancelledEvent) payloadCaptor.getValue();
            assertThat(event.reservationUuid()).isEqualTo(active.getUuid());
            assertThat(event.carUuid()).isEqualTo(active.getCar().getUuid());
        }
    }
}
