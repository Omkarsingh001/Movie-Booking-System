package com.moviebooking.movie_booking_backend.dto;

import com.moviebooking.movie_booking_backend.entity.BookingStatus;
import com.moviebooking.movie_booking_backend.entity.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class AdminBookingResponse {
    private Long id;
    private String reference;
    private BookingStatus status;
    private String customerName;
    private String customerEmail;
    private String movieTitle;
    private String cinemaName;
    private String screenName;
    private LocalDateTime showStartTime;
    private String seats;
    private int seatCount;
    private BigDecimal totalAmount;
    private PaymentStatus paymentStatus;
    private LocalDateTime createdAt;
}
