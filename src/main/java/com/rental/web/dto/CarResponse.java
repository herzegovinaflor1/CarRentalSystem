package com.rental.web.dto;

import com.rental.domain.Car;
import com.rental.domain.CarType;

import java.util.UUID;

public record CarResponse(
        UUID uuid,
        CarType type,
        String model
) {
    public static CarResponse from(Car car) {
        return new CarResponse(car.getUuid(), car.getType(), car.getModel());
    }
}
