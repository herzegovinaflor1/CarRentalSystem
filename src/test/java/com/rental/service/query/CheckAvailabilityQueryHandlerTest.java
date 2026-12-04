package com.rental.service.query;

import com.rental.cache.AvailabilityCache;
import com.rental.domain.Car;
import com.rental.domain.CarType;
import com.rental.exception.InvalidReservationException;
import com.rental.outbox.OutboxEventPublisher;
import com.rental.outbox.event.CarAvailabilityCheckedEvent;
import com.rental.repository.CarRepository;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CheckAvailabilityQueryHandlerTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 1, 10, 10, 0);

    @Mock
    private CarRepository carRepository;
    @Mock
    private OutboxEventPublisher outboxEventPublisher;
    @Mock
    private AvailabilityCache availabilityCache;

    private CheckAvailabilityQueryHandler handler;

    @BeforeEach
    void setUp() {
        handler = new CheckAvailabilityQueryHandler(carRepository, outboxEventPublisher, availabilityCache);
    }

    private Car sedan(String code) {
        return new Car(code, CarType.SEDAN, "Toyota Camry", new BigDecimal("50.00"));
    }

    @Nested
    @DisplayName("cache hit")
    class CacheHit {

        @Test
        void returnsTheCachedCarsWithoutQueryingTheRepository() {
            var cachedCars = List.of(sedan("SEDAN-01"));
            when(availabilityCache.get(CarType.SEDAN, START, START.plusDays(3))).thenReturn(cachedCars);

            var result = handler.handle(new CheckAvailabilityQuery(CarType.SEDAN, START, 3));

            assertThat(result).isSameAs(cachedCars);
            verify(carRepository, never()).findAvailableCars(any(), any(), any());
            verify(availabilityCache, never()).put(any(), any(), any(), any());
        }
    }

    @Nested
    @DisplayName("cache miss")
    class CacheMiss {

        @Test
        void queriesTheRepositoryAndPopulatesTheCache() {
            var carsFromRepository = List.of(sedan("SEDAN-01"), sedan("SEDAN-02"));
            when(availabilityCache.get(CarType.SEDAN, START, START.plusDays(3))).thenReturn(null);
            when(carRepository.findAvailableCars(CarType.SEDAN, START, START.plusDays(3))).thenReturn(carsFromRepository);

            var result = handler.handle(new CheckAvailabilityQuery(CarType.SEDAN, START, 3));

            assertThat(result).isSameAs(carsFromRepository);
            verify(availabilityCache).put(CarType.SEDAN, START, START.plusDays(3), carsFromRepository);
        }
    }

    @Nested
    @DisplayName("outbox notification")
    class OutboxNotification {

        @Test
        void publishesACarAvailabilityCheckedEventWithTheResultCount() {
            var carsFromRepository = List.of(sedan("SEDAN-01"));
            when(availabilityCache.get(any(), any(), any())).thenReturn(null);
            when(carRepository.findAvailableCars(any(), any(), any())).thenReturn(carsFromRepository);

            handler.handle(new CheckAvailabilityQuery(CarType.SEDAN, START, 3));

            ArgumentCaptor<Object> payloadCaptor = ArgumentCaptor.forClass(Object.class);
            verify(outboxEventPublisher).publish(eq("CarAvailabilityQuery"), any(), eq("CarAvailabilityChecked"), payloadCaptor.capture());

            var event = (CarAvailabilityCheckedEvent) payloadCaptor.getValue();
            assertThat(event.carType()).isEqualTo(CarType.SEDAN);
            assertThat(event.startDateTime()).isEqualTo(START);
            assertThat(event.endDateTime()).isEqualTo(START.plusDays(3));
            assertThat(event.availableCount()).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("invalid input")
    class InvalidInput {

        @Test
        void rejectsANonPositiveNumberOfDays() {
            assertThatThrownBy(() -> handler.handle(new CheckAvailabilityQuery(CarType.SEDAN, START, 0)))
                    .isInstanceOf(InvalidReservationException.class);
        }
    }
}
