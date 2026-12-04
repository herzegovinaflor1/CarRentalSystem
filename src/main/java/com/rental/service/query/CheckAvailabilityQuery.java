package com.rental.service.query;

import com.rental.cqrs.Query;
import com.rental.domain.Car;
import com.rental.domain.CarType;

import java.time.LocalDateTime;
import java.util.List;

public record CheckAvailabilityQuery(CarType carType, LocalDateTime startDateTime, int days) implements Query<List<Car>> {
}
