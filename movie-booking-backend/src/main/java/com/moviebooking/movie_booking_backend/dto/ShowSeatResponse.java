package com.moviebooking.movie_booking_backend.dto;


import com.moviebooking.movie_booking_backend.entity.SeatStatus;
import com.moviebooking.movie_booking_backend.entity.SeatType;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
public class ShowSeatResponse {

    private Long seatId;
    private String rowLabel;
    private Integer seatNumber;
    private SeatType seatType;
    private SeatStatus status;
    private BigDecimal price;
}
