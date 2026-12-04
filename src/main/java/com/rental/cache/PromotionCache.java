package com.rental.cache;

import com.rental.domain.CarPromotion;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class PromotionCache {

    private final Map<Long, Optional<CarPromotion>> store = new ConcurrentHashMap<>();

    public Optional<CarPromotion> get(Long carId) {
        return store.getOrDefault(carId, Optional.empty());
    }

    public void put(Long carId, Optional<CarPromotion> promotion) {
        store.put(carId, promotion);
    }

}
