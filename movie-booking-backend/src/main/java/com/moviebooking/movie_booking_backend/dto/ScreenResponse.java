package com.moviebooking.movie_booking_backend.dto;


import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ScreenResponse {

    private Long id;
    private String name;
    private Long cinemaId;
    private String cinemaName;
    private long seatCount;
}
