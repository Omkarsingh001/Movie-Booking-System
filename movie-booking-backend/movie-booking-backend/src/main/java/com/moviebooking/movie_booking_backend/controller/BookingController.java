package com.moviebooking.movie_booking_backend.controller;


import com.moviebooking.movie_booking_backend.dto.BookingResponse;
import com.moviebooking.movie_booking_backend.dto.HoldRequest;
import com.moviebooking.movie_booking_backend.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    @PostMapping("/holds")
    public ResponseEntity<BookingResponse> createHold(@Valid @RequestBody HoldRequest request,
                                                      @AuthenticationPrincipal Jwt jwt){
        Long userId = Long.valueOf(jwt.getSubject());
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.createHold(userId,request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookingResponse> getBooking(@PathVariable Long id,
                                                      @AuthenticationPrincipal Jwt jwt){
        Long userId = Long.valueOf(jwt.getSubject());
        return ResponseEntity.ok(bookingService.getBooking(id,userId));
    }

    @GetMapping("/my")
    public ResponseEntity<List<BookingResponse>> myBookings(@AuthenticationPrincipal Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        return ResponseEntity.ok(bookingService.getMyBookings(userId));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<BookingResponse> cancelBooking(@PathVariable Long id,
                                                         @AuthenticationPrincipal Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        return ResponseEntity.ok(bookingService.cancelBooking(id, userId));
    }

    @DeleteMapping("/holds/{id}")
    public ResponseEntity<Void> releaseHold(@PathVariable Long id,
                                            @AuthenticationPrincipal Jwt jwt){
        Long userId = Long.valueOf(jwt.getSubject());
        bookingService.releaseHold(id,userId);
        return ResponseEntity.noContent().build();
    }
}
