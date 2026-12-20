package com.moviebooking.movie_booking_backend.dto;


import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class PaymentFailureRequest {

    @NotBlank private String razorpayOrderId;
    private String reason;
}
