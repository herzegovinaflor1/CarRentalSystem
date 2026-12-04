package com.rental.service.query;

import com.rental.domain.Car;
import com.rental.domain.CarType;
import com.rental.domain.CustomerData;
import com.rental.domain.Reservation;
import com.rental.domain.TimeRange;
import com.rental.repository.ReservationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AllReservationsQueryHandlerTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Test
    void returnsEveryReservationFromTheRepository() {
        var car = new Car("SEDAN-01", CarType.SEDAN, "Toyota Camry", new BigDecimal("50.00"));
        var customer = new CustomerData("jane.doe@example.com", "Jane", "Doe", "USA", "+1-202-555-0176");
        var reservations = List.of(new Reservation(car, "public-profile", List.of(), customer,
                TimeRange.ofDays(LocalDateTime.of(2026, 1, 10, 10, 0), 3), new BigDecimal("150.00")));
        when(reservationRepository.findAllWithCar()).thenReturn(reservations);

        var handler = new AllReservationsQueryHandler(reservationRepository);

        assertThat(handler.handle(new AllReservationsQuery())).isSameAs(reservations);
    }
}
