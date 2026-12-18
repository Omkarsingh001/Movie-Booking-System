package com.moviebooking.movie_booking_backend.controller;

import com.moviebooking.movie_booking_backend.dto.SeatLayoutRequest;
import com.moviebooking.movie_booking_backend.dto.SeatResponse;
import com.moviebooking.movie_booking_backend.service.SeatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/screens/{screenId}/seats")
@RequiredArgsConstructor
public class SeatController {

    private final SeatService seatService;

    @PostMapping("/generate")
    public ResponseEntity<List<SeatResponse>> generateSeats(@PathVariable Long screenId, @Valid @RequestBody SeatLayoutRequest request){
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(seatService.generateSeats(screenId, request));
    }

    @GetMapping
    public ResponseEntity<List<SeatResponse>> getSeats(@PathVariable Long screenId){
        return ResponseEntity.ok(seatService.getSeatsByScreen(screenId));
    }

}
