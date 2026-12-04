package com.rental.service.query;

import com.rental.domain.Car;
import com.rental.domain.CarType;
import com.rental.repository.CarRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AllCarsQueryHandlerTest {

    @Mock
    private CarRepository carRepository;

    @Test
    void returnsEveryCarFromTheRepository() {
        var cars = List.of(new Car("SEDAN-01", CarType.SEDAN, "Toyota Camry", new BigDecimal("50.00")));
        when(carRepository.findAll()).thenReturn(cars);

        var handler = new AllCarsQueryHandler(carRepository);

        assertThat(handler.handle(new AllCarsQuery())).isSameAs(cars);
    }
}
