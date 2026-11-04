package com.moviebooking.movie_booking_backend.dto;


import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SeatLayoutRequest {

    @NotNull(message = "Rows is required")
    @Min(value = 1, message = "At least 1 row")
    @Max(value = 26, message = "At most 26 rows")
    private Integer rows;

    @NotNull(message = "Seats per row is required")
    @Min(value = 1 , message = "At least 1 seat per row")
    @Max(value = 30, message = "At most 30 seats per row")
    private Integer seatsPerRow;

    @Min(value = 0, message = "Cannot be negative")
    private Integer premiumRows = 0 ;
}
