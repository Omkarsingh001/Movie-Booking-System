package com.moviebooking.movie_booking_backend.controller;

import com.moviebooking.movie_booking_backend.dto.*;
import com.moviebooking.movie_booking_backend.entity.BookingStatus;
import com.moviebooking.movie_booking_backend.entity.PaymentStatus;
import com.moviebooking.movie_booking_backend.service.AdminService;
import com.moviebooking.movie_booking_backend.service.ShowService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final ShowService showService;

    @GetMapping("/stats")
    public ResponseEntity<AdminStatsResponse> stats() {
        return ResponseEntity.ok(adminService.getStats());
    }

    @GetMapping("/bookings")
    public ResponseEntity<PageResponse<AdminBookingResponse>> bookings(
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(adminService.searchBookings(status, search, page, size));
    }

    @GetMapping("/payments")
    public ResponseEntity<PageResponse<AdminPaymentResponse>> payments(
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(adminService.searchPayments(status, search, page, size));
    }

    @GetMapping("/shows")
    public ResponseEntity<PageResponse<ShowResponse>> shows(
            @RequestParam(defaultValue = "true") boolean upcomingOnly,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(showService.searchAdminShows(upcomingOnly, search, page, size));
    }
}