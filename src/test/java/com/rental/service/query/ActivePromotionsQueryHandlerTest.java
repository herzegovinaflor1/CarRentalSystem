package com.rental.service.query;

import com.rental.cache.PromotionCache;
import com.rental.domain.Car;
import com.rental.domain.CarPromotion;
import com.rental.domain.CarType;
import com.rental.repository.CarPromotionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ActivePromotionsQueryHandlerTest {

    @Mock
    private CarPromotionRepository carPromotionRepository;
    @Mock
    private PromotionCache promotionCache;

    private ActivePromotionsQueryHandler handler;

    @BeforeEach
    void setUp() {
        handler = new ActivePromotionsQueryHandler(carPromotionRepository, promotionCache);
    }

    private Car carWithId(long id) {
        var car = new Car("SEDAN-0" + id, CarType.SEDAN, "Toyota Camry", new BigDecimal("50.00"));
        ReflectionTestUtils.setField(car, "id", id);
        return car;
    }

    @Test
    void returnsAnEmptyMapWhenGivenNoCars() {
        var result = handler.handle(new ActivePromotionsQuery(List.of()));

        assertThat(result).isEmpty();
        verifyNoInteractions(carPromotionRepository);
    }

    @Nested
    @DisplayName("cache hit")
    class CacheHit {

        @Test
        void returnsThePromotionWithoutQueryingTheRepository() {
            var car = carWithId(1L);
            var promotion = new CarPromotion(car, "Booking.com", "15% off", new BigDecimal("15"));
            when(promotionCache.get(1L)).thenReturn(Optional.of(promotion));

            var result = handler.handle(new ActivePromotionsQuery(List.of(car)));

            assertThat(result).containsExactly(java.util.Map.entry(1L, promotion));
            verifyNoInteractions(carPromotionRepository);
        }
    }

    @Nested
    @DisplayName("cache miss")
    class CacheMiss {

        @Test
        void queriesTheRepositoryOnlyForCarsMissingFromTheCache() {
            var cachedCar = carWithId(1L);
            var uncachedCar = carWithId(2L);
            var cachedPromotion = new CarPromotion(cachedCar, "Booking.com", "15% off", new BigDecimal("15"));
            var loadedPromotion = new CarPromotion(uncachedCar, "Expedia", "10% off", new BigDecimal("10"));

            when(promotionCache.get(1L)).thenReturn(Optional.of(cachedPromotion));
            when(promotionCache.get(2L)).thenReturn(Optional.empty());
            when(carPromotionRepository.findByCar_IdInAndActiveTrue(List.of(2L))).thenReturn(List.of(loadedPromotion));

            var result = handler.handle(new ActivePromotionsQuery(List.of(cachedCar, uncachedCar)));

            assertThat(result).containsOnly(
                    java.util.Map.entry(1L, cachedPromotion),
                    java.util.Map.entry(2L, loadedPromotion)
            );
            verify(carPromotionRepository).findByCar_IdInAndActiveTrue(List.of(2L));
        }

        @Test
        void omitsACarFromTheResultWhenItHasNoActivePromotion() {
            var car = carWithId(1L);
            when(promotionCache.get(1L)).thenReturn(Optional.empty());
            when(carPromotionRepository.findByCar_IdInAndActiveTrue(List.of(1L))).thenReturn(List.of());

            var result = handler.handle(new ActivePromotionsQuery(List.of(car)));

            assertThat(result).isEmpty();
            verify(promotionCache).put(1L, Optional.empty());
        }

        @Test
        @DisplayName("BUG: re-queries the repository for a car already cached as having no promotion, " +
                "because PromotionCache.get() cannot distinguish 'cached: no promotion' from 'never cached' " +
                "(both return Optional.empty()) - the negative cache entry is written but never actually read back")
        void negativeCacheEntryIsNeverHonoredOnSubsequentLookups() {
            var car = carWithId(1L);
            // Simulates a prior lookup that cached "no active promotion" via promotionCache.put(1L, Optional.empty()).
            when(promotionCache.get(1L)).thenReturn(Optional.empty());
            when(carPromotionRepository.findByCar_IdInAndActiveTrue(List.of(1L))).thenReturn(List.of());

            handler.handle(new ActivePromotionsQuery(List.of(car)));

            // A correctly-functioning negative cache would skip this repository call entirely.
            verify(carPromotionRepository).findByCar_IdInAndActiveTrue(List.of(1L));
        }
    }
}
