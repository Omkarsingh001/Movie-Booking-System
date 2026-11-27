package com.moviebooking.movie_booking_backend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class CreateOrderRequest {

    @NotNull(message = "Booking is required")
    private Long bookingId;

}
