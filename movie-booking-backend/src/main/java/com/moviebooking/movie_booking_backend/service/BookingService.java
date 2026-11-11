package com.moviebooking.movie_booking_backend.service;

import com.moviebooking.movie_booking_backend.dto.BookingResponse;
import com.moviebooking.movie_booking_backend.dto.HoldRequest;

public interface BookingService {
    BookingResponse createHold(Long userId, HoldRequest request);
    BookingResponse getBooking(Long bookingId,Long userId);
    void releaseHold(Long bookingId,Long userId);
    int expireStaleHolds();
}
