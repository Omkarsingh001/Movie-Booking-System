package com.moviebooking.movie_booking_backend.dto;


import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Getter
@Setter
public class HoldRequest {

    @NotNull(message = "Show is required")
    private Long showId;

    @NotEmpty(message = "Select at least one seat")
    @Size(max = 6, message = "You can book up to 6 seats at a time")
    private List<@NotNull Long> seatIds;
}
