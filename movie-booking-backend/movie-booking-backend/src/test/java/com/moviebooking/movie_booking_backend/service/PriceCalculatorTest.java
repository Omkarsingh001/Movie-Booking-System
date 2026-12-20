package com.moviebooking.movie_booking_backend.service;

import com.moviebooking.movie_booking_backend.service.PriceCalculator;
import com.moviebooking.movie_booking_backend.entity.SeatType;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class PriceCalculatorTest {

    private final PriceCalculator calculator = new PriceCalculator();

    @Test
    void regularSeatCostsTheBasePrice() {
        assertThat(calculator.seatPrice(
                new BigDecimal("250.00"), SeatType.REGULAR))
                .isEqualByComparingTo("250.00");
    }

    @Test
    void premiumSeatCostsOneAndAHalfTimesTheBasePrice() {
        assertThat(calculator.seatPrice(
                new BigDecimal("250.00"), SeatType.PREMIUM))
                .isEqualByComparingTo("375.00");
    }

    @Test
    void reclinerSeatCostsDoubleTheBasePrice() {
        assertThat(calculator.seatPrice(
                new BigDecimal("250.00"), SeatType.RECLINER))
                .isEqualByComparingTo("500.00");
    }

    @Test
    void resultIsRoundedToTwoDecimalPlaces() {
        assertThat(calculator.seatPrice(
                new BigDecimal("199.99"), SeatType.PREMIUM))
                .isEqualByComparingTo("299.99");
    }
}
