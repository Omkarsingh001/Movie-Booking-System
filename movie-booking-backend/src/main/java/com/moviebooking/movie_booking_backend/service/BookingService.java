package com.moviebooking.movie_booking_backend.service;

import com.moviebooking.movie_booking_backend.dto.BookingResponse;
import com.moviebooking.movie_booking_backend.dto.HoldRequest;

import java.util.List;

public interface BookingService {
    BookingResponse createHold(Long userId, HoldRequest request);
    BookingResponse getBooking(Long bookingId,Long userId);
    void releaseHold(Long bookingId,Long userId);
    int expireStaleHolds();

    List<BookingResponse> getMyBookings(Long userId);
    BookingResponse cancelBooking(Long bookingId, Long userId);
}
