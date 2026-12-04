package com.rental.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.rental.domain.Car;
import com.rental.domain.CarPromotion;
import com.rental.service.PricingService.PriceQuote;
import com.rental.domain.CarType;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record AvailableCarResponse(
        UUID uuid,
        CarType type,
        String model,
        BigDecimal totalPrice,
        List<AdditionalResponse> additionals,
        List<CharacteristicResponse> characteristics,
        @JsonProperty("promotion_offer") String promotionOffer
) {

    public static AvailableCarResponse from(Car car, PriceQuote quote, CarPromotion promotion) {
        List<AdditionalResponse> additionalDtos = car.getAdditionals().stream()
                .map(a -> new AdditionalResponse(a.getUuid(), a.getKey(), a.getValue(), a.getPrice()))
                .toList();

        List<CharacteristicResponse> characteristicDtos = car.getCharacteristics().entrySet().stream()
                .map(e -> new CharacteristicResponse(e.getKey(), e.getValue()))
                .toList();

        return new AvailableCarResponse(
                car.getUuid(),
                car.getType(),
                car.getModel(),
                quote.totalPrice(),
                additionalDtos,
                characteristicDtos,
                promotion != null ? promotion.offerText() : null
        );
    }

    public record AdditionalResponse(UUID uuid, String key, String value, BigDecimal price) {
    }

    public record CharacteristicResponse(String key, String value) {
    }
}
