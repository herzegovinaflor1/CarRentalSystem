package com.rental.service.query;

import com.rental.cache.AvailabilityCache;
import com.rental.cqrs.QueryHandler;
import com.rental.domain.Car;
import com.rental.domain.TimeRange;
import com.rental.outbox.OutboxEventPublisher;
import com.rental.outbox.event.CarAvailabilityCheckedEvent;
import com.rental.repository.CarRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CheckAvailabilityQueryHandler implements QueryHandler<CheckAvailabilityQuery, List<Car>> {

    private final CarRepository carRepository;
    private final OutboxEventPublisher outboxEventPublisher;
    private final AvailabilityCache availabilityCache;

    public CheckAvailabilityQueryHandler(
            CarRepository carRepository,
            OutboxEventPublisher outboxEventPublisher,
            AvailabilityCache availabilityCache
    ) {
        this.carRepository = carRepository;
        this.outboxEventPublisher = outboxEventPublisher;
        this.availabilityCache = availabilityCache;
    }

    @Override
    @Transactional
    public List<Car> handle(CheckAvailabilityQuery query) {
        var requestedRange = TimeRange.ofDays(query.startDateTime(), query.days());

        var availableCars = availabilityCache.get(query.carType(), requestedRange.getStart(), requestedRange.getEnd());
        if (availableCars == null) {
            availableCars = carRepository.findAvailableCars(
                    query.carType(),
                    requestedRange.getStart(),
                    requestedRange.getEnd()
            );
            availabilityCache.put(query.carType(), requestedRange.getStart(), requestedRange.getEnd(), availableCars);
        }

        outboxEventPublisher.publish(
                "CarAvailabilityQuery",
                UUID.randomUUID().toString(),
                "CarAvailabilityChecked",
                new CarAvailabilityCheckedEvent(
                        query.carType(),
                        requestedRange.getStart(),
                        requestedRange.getEnd(),
                        availableCars.size()
                )
        );

        return availableCars;
    }
}
