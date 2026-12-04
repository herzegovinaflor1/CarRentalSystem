package com.rental.service.query;

import com.rental.cache.PromotionCache;
import com.rental.cqrs.QueryHandler;
import com.rental.domain.Car;
import com.rental.domain.CarPromotion;
import com.rental.repository.CarPromotionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ActivePromotionsQueryHandler implements QueryHandler<ActivePromotionsQuery, Map<Long, CarPromotion>> {

    private final CarPromotionRepository carPromotionRepository;
    private final PromotionCache promotionCache;

    public ActivePromotionsQueryHandler(CarPromotionRepository carPromotionRepository, PromotionCache promotionCache) {
        this.carPromotionRepository = carPromotionRepository;
        this.promotionCache = promotionCache;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, CarPromotion> handle(ActivePromotionsQuery query) {
        var carIds = query.cars().stream()
                .map(Car::getId)
                .toList();

        Map<Long, CarPromotion> result = new HashMap<>(carIds.size());
        List<Long> misses = new ArrayList<>();

        carIds.forEach(carId ->
                promotionCache.get(carId).ifPresentOrElse(
                        promotion -> result.put(carId, promotion),
                        () -> misses.add(carId)
                )
        );

        if (!misses.isEmpty()) {
            Map<Long, CarPromotion> loaded = carPromotionRepository.findByCar_IdInAndActiveTrue(misses).stream()
                    .collect(Collectors.toMap(p -> p.getCar().getId(), Function.identity()));

            misses.forEach(carId -> {
                CarPromotion promotion = loaded.get(carId);
                promotionCache.put(carId, Optional.ofNullable(promotion));
                if (promotion != null) {
                    result.put(carId, promotion);
                }
            });
        }

        return result;
    }
}
