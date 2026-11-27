package com.moviebooking.movie_booking_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
public class AdminStatsResponse {
    private long movies;
    private long cinemas;
    private long screens;
    private long upcomingShows;
    private long confirmedBookings;
    private long customers;
    private BigDecimal revenue;    // sum of PAID payments (refunded ones are not counted)
    private BigDecimal refunded;
}
