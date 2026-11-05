package com.moviebooking.movie_booking_backend.controller;

import com.moviebooking.movie_booking_backend.dto.ShowRequest;
import com.moviebooking.movie_booking_backend.dto.ShowResponse;
import com.moviebooking.movie_booking_backend.dto.ShowSeatResponse;
import com.moviebooking.movie_booking_backend.service.SeatService;
import com.moviebooking.movie_booking_backend.service.ShowService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ShowController {

    private final ShowService showService;
    private final SeatService seatService;

    @PostMapping("/admin/shows")
    public ResponseEntity<ShowResponse> createShow(@Valid @RequestBody ShowRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(showService.createShow(request));
    }

    @DeleteMapping("/admin/shows/{id}")
    public ResponseEntity<Void> deleteShow(@PathVariable Long id) {
        showService.deleteShow(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/shows")
    public ResponseEntity<List<ShowResponse>> searchShows(
            @RequestParam Long movieId,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(showService.searchShows(movieId, city, date));
    }

    @GetMapping("/shows/{id}")
    public ResponseEntity<ShowResponse> getShow(@PathVariable Long id) {
        return ResponseEntity.ok(showService.getShowById(id));
    }
    @GetMapping("/shows/{id}/seats")
    public ResponseEntity<List<ShowSeatResponse>> getShowSeats(@PathVariable Long id) {
        return ResponseEntity.ok(seatService.getSeatsForShow(id));
    }
}
