package com.rental.cache;

import com.rental.domain.Car;
import com.rental.domain.CarType;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class AvailabilityCache {

    private final Map<Key, List<Car>> store = new ConcurrentHashMap<>();

    public List<Car> get(CarType carType, LocalDateTime start, LocalDateTime end) {
        return store.get(new Key(carType, start, end));
    }

    public void put(CarType carType, LocalDateTime start, LocalDateTime end, List<Car> availableCars) {
        store.put(new Key(carType, start, end), availableCars);
    }

    public void evict(CarType carType) {
        store.keySet().removeIf(key -> key.carType() == carType);
    }

    private record Key(CarType carType, LocalDateTime start, LocalDateTime end) {
    }
}
