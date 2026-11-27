package com.moviebooking.movie_booking_backend.service;

import com.moviebooking.movie_booking_backend.dto.PageResponse;
import com.moviebooking.movie_booking_backend.dto.ShowRequest;
import com.moviebooking.movie_booking_backend.dto.ShowResponse;

import java.time.LocalDate;
import java.util.List;

public interface ShowService {

    ShowResponse createShow(ShowRequest request);
    ShowResponse getShowById(Long id);
    List<ShowResponse> searchShows(Long movieId, String city, LocalDate date);
    void deleteShow(Long id);

    PageResponse<ShowResponse> searchAdminShows(boolean upcomingOnly, String search, int page, int size);
}
