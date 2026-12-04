package com.rental.service.query;

import com.rental.cqrs.Query;
import com.rental.domain.Car;
import com.rental.domain.CarPromotion;

import java.util.List;
import java.util.Map;

public record ActivePromotionsQuery(List<Car> cars) implements Query<Map<Long, CarPromotion>> {
}
