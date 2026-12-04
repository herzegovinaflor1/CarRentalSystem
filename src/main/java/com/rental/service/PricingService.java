package com.rental.service;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class PricingService {

    private static final BigDecimal MAX_DISCOUNT = new BigDecimal("0.20");
    private static final BigDecimal MIN_DISCOUNT = BigDecimal.ZERO;

    public PriceQuote calculateQuote(BigDecimal dailyRate, int days) {
        if (days <= 0) {
            throw new IllegalArgumentException("Days must be at least 1");
        }

        BigDecimal discountRate = resolveDiscountRate(days)
                .max(MIN_DISCOUNT)
                .min(MAX_DISCOUNT);

        BigDecimal baseTotal = dailyRate.multiply(BigDecimal.valueOf(days));
        BigDecimal multiplier = BigDecimal.ONE.subtract(discountRate);
        BigDecimal finalPrice = baseTotal.multiply(multiplier).setScale(2, RoundingMode.HALF_UP);

        int discountPercent = discountRate.multiply(BigDecimal.valueOf(100)).intValue();

        return new PriceQuote(finalPrice, discountPercent);
    }

    private BigDecimal resolveDiscountRate(int days) {
        if (days >= 14) {
            return new BigDecimal("0.20");
        }
        if (days >= 7) {
            return new BigDecimal("0.15");
        }
        if (days >= 3) {
            return new BigDecimal("0.10");
        }
        return BigDecimal.ZERO;
    }

    public record PriceQuote(BigDecimal totalPrice, int discountPercent) {
    }

}
