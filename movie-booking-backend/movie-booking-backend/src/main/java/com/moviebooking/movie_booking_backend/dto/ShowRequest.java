package com.moviebooking.movie_booking_backend.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
public class ShowRequest {

    @NotNull(message = "Movie is required")
    private Long movieId;

    @NotNull(message = "Screen is required")
    private Long screenId;

    @NotNull(message = "Start time is required")
    @Future(message = "Show time must be in the future")
    private LocalDateTime startTime;

    @NotNull(message = "Price is required")
    @Positive(message = "Price must be positive")
    @Digits(integer = 6, fraction = 2, message = "Price format is invalid")
    private BigDecimal price;
}
