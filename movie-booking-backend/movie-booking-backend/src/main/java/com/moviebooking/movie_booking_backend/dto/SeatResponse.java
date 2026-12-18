package com.moviebooking.movie_booking_backend.dto;


import com.moviebooking.movie_booking_backend.entity.SeatType;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class SeatResponse {
    private Long id;
    private String rowLabel;
    private Integer seatNumber;
    private SeatType seatType;

}
