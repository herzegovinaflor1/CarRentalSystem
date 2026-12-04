package com.rental.service.query;

import com.rental.cqrs.Query;
import com.rental.domain.Car;

import java.util.List;

public record AllCarsQuery() implements Query<List<Car>> {
}
