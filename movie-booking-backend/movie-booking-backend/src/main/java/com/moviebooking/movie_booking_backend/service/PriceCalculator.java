package com.moviebooking.movie_booking_backend.service;


import com.moviebooking.movie_booking_backend.entity.SeatType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class PriceCalculator {


    public BigDecimal seatPrice(BigDecimal basePrice, SeatType type){
        BigDecimal multiplier = switch (type) {
            case REGULAR -> new BigDecimal("1.00");
            case PREMIUM -> new BigDecimal("1.50");
            case RECLINER -> new BigDecimal("2.00");
        };
        return basePrice.multiply(multiplier).setScale(2, RoundingMode.HALF_UP);
    }
}
