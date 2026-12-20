package com.moviebooking.movie_booking_backend.dto;


import com.moviebooking.movie_booking_backend.entity.BookingStatus;
import com.moviebooking.movie_booking_backend.entity.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class PaymentResultResponse {

    private Long bookingId;
    private BookingStatus bookingStatus;
    private PaymentStatus paymentStatus;
}
