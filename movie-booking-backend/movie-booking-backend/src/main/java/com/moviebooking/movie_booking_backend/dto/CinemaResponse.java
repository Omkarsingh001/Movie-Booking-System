package com.moviebooking.movie_booking_backend.dto;


import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class CinemaResponse {

    private Long id;
    private String name;
    private String city;
    private String address;
}
