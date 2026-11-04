package com.moviebooking.movie_booking_backend.service;

import com.moviebooking.movie_booking_backend.dto.SeatLayoutRequest;
import com.moviebooking.movie_booking_backend.dto.SeatResponse;

import java.util.List;

public interface SeatService {
    List<SeatResponse> generateSeats(Long screenId, SeatLayoutRequest request);
    List<SeatResponse> getSeatsByScreen(Long screenId);

}
