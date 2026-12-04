package com.rental.service.query;

import com.rental.cqrs.QueryHandler;
import com.rental.domain.Car;
import com.rental.repository.CarRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AllCarsQueryHandler implements QueryHandler<AllCarsQuery, List<Car>> {

    private final CarRepository carRepository;

    public AllCarsQueryHandler(CarRepository carRepository) {
        this.carRepository = carRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Car> handle(AllCarsQuery query) {
        return carRepository.findAll();
    }
}
