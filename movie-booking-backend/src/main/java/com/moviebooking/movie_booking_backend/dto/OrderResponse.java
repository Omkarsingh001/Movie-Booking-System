package com.moviebooking.movie_booking_backend.dto;


import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class OrderResponse {

    private String keyId;       // the PUBLIC key id; the secret never leaves the server
    private String orderId;
    private long amount;        // in paise
    private String currency;
    private Long bookingId;
    private String reference;
}
