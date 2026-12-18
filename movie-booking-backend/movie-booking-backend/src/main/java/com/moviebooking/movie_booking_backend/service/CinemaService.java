package com.moviebooking.movie_booking_backend.service;


import com.moviebooking.movie_booking_backend.dto.CinemaRequest;
import com.moviebooking.movie_booking_backend.dto.CinemaResponse;

import java.util.List;

public interface CinemaService {
    CinemaResponse createCinema(CinemaRequest request);
    CinemaResponse getCinemaById(Long id);
    List<CinemaResponse> getCinemas(String city);
    CinemaResponse updateCinema(Long id,CinemaRequest request);

    void deleteCinema(Long id);
}
