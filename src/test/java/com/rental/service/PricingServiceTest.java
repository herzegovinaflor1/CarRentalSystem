package com.rental.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PricingServiceTest {

    private final PricingService pricingService = new PricingService();

    @Nested
    @DisplayName("when the rental is shorter than 3 days")
    class NoDiscountTier {

        @Test
        void appliesNoDiscountForASingleDay() {
            var quote = pricingService.calculateQuote(new BigDecimal("50.00"), 1);

            assertThat(quote.totalPrice()).isEqualByComparingTo("50.00");
            assertThat(quote.discountPercent()).isZero();
        }

        @Test
        void appliesNoDiscountJustBelowTheThreeDayThreshold() {
            var quote = pricingService.calculateQuote(new BigDecimal("50.00"), 2);

            assertThat(quote.totalPrice()).isEqualByComparingTo("100.00");
            assertThat(quote.discountPercent()).isZero();
        }
    }

    @Nested
    @DisplayName("when the rental is 3-6 days")
    class ShortTermDiscountTier {

        @Test
        void appliesTenPercentDiscountAtTheThreeDayThreshold() {
            var quote = pricingService.calculateQuote(new BigDecimal("50.00"), 3);

            assertThat(quote.totalPrice()).isEqualByComparingTo("135.00");
            assertThat(quote.discountPercent()).isEqualTo(10);
        }

        @Test
        void appliesTenPercentDiscountJustBelowTheSevenDayThreshold() {
            var quote = pricingService.calculateQuote(new BigDecimal("50.00"), 6);

            assertThat(quote.totalPrice()).isEqualByComparingTo("270.00");
            assertThat(quote.discountPercent()).isEqualTo(10);
        }
    }

    @Nested
    @DisplayName("when the rental is 7-13 days")
    class MidTermDiscountTier {

        @Test
        void appliesFifteenPercentDiscountAtTheSevenDayThreshold() {
            var quote = pricingService.calculateQuote(new BigDecimal("50.00"), 7);

            assertThat(quote.totalPrice()).isEqualByComparingTo("297.50");
            assertThat(quote.discountPercent()).isEqualTo(15);
        }

        @Test
        void appliesFifteenPercentDiscountJustBelowTheFourteenDayThreshold() {
            var quote = pricingService.calculateQuote(new BigDecimal("50.00"), 13);

            assertThat(quote.totalPrice()).isEqualByComparingTo("552.50");
            assertThat(quote.discountPercent()).isEqualTo(15);
        }
    }

    @Nested
    @DisplayName("when the rental is 14 days or longer")
    class LongTermDiscountTier {

        @Test
        void appliesTwentyPercentDiscountAtTheFourteenDayThreshold() {
            var quote = pricingService.calculateQuote(new BigDecimal("50.00"), 14);

            assertThat(quote.totalPrice()).isEqualByComparingTo("560.00");
            assertThat(quote.discountPercent()).isEqualTo(20);
        }

        @Test
        void neverExceedsTwentyPercentDiscountForVeryLongRentals() {
            var quote = pricingService.calculateQuote(new BigDecimal("50.00"), 365);

            assertThat(quote.discountPercent()).isEqualTo(20);
        }
    }

    @Nested
    @DisplayName("rounding")
    class Rounding {

        @Test
        void roundsTheFinalPriceHalfUpToTwoDecimalPlaces() {
            var quote = pricingService.calculateQuote(new BigDecimal("10.005"), 1);

            assertThat(quote.totalPrice()).isEqualByComparingTo("10.01");
        }
    }

    @Nested
    @DisplayName("invalid input")
    class InvalidInput {

        @Test
        void rejectsZeroDays() {
            assertThatThrownBy(() -> pricingService.calculateQuote(new BigDecimal("50.00"), 0))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Days must be at least 1");
        }

        @Test
        void rejectsNegativeDays() {
            assertThatThrownBy(() -> pricingService.calculateQuote(new BigDecimal("50.00"), -1))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }
}
