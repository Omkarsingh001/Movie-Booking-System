package com.moviebooking.movie_booking_backend.service;

import com.moviebooking.movie_booking_backend.dto.AdminBookingResponse;
import com.moviebooking.movie_booking_backend.dto.AdminPaymentResponse;
import com.moviebooking.movie_booking_backend.dto.AdminStatsResponse;
import com.moviebooking.movie_booking_backend.dto.PageResponse;
import com.moviebooking.movie_booking_backend.entity.BookingStatus;
import com.moviebooking.movie_booking_backend.entity.PaymentStatus;

public interface AdminService {
    AdminStatsResponse getStats();
    PageResponse<AdminBookingResponse> searchBookings(BookingStatus status, String search, int page, int size);
    PageResponse<AdminPaymentResponse> searchPayments(PaymentStatus status, String search, int page, int size);
}
