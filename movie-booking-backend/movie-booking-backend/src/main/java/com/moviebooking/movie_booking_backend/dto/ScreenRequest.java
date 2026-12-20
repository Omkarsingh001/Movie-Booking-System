package com.moviebooking.movie_booking_backend.dto;


import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ScreenRequest {

    @NotBlank(message = "Screen name is required")
    private String name;
}
