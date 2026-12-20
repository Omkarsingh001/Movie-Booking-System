package com.moviebooking.movie_booking_backend.service;

import com.moviebooking.movie_booking_backend.dto.ScreenRequest;
import com.moviebooking.movie_booking_backend.dto.ScreenResponse;

import java.util.List;

public interface ScreenService {
    ScreenResponse createScreen(Long cinemaId, ScreenRequest request);
    List<ScreenResponse> getScreensByCinema(Long cinemaId);
    ScreenResponse getScreenById(Long id);
    void deleteScreen(Long id);
}
