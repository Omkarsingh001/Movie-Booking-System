package com.moviebooking.movie_booking_backend.controller;


import com.moviebooking.movie_booking_backend.dto.ScreenRequest;
import com.moviebooking.movie_booking_backend.dto.ScreenResponse;
import com.moviebooking.movie_booking_backend.entity.Screen;
import com.moviebooking.movie_booking_backend.service.ScreenService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ScreenController {

    private final ScreenService screenService;

    @PostMapping("/cinemas/{cinemaId}/screens")
    public ResponseEntity<ScreenResponse> createScreen(@PathVariable Long cinemaId, @Valid @RequestBody ScreenRequest request){
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(screenService.createScreen(cinemaId,request));
    }
    @GetMapping("/cinemas/{cinemaId}/screens")
    public ResponseEntity<List<ScreenResponse>> getScreensByCinema(@PathVariable Long cinemaId) {
        return ResponseEntity.ok(screenService.getScreensByCinema(cinemaId));
    }

    @GetMapping("/screens/{id}")
    public ResponseEntity<ScreenResponse> getScreenById(@PathVariable Long id) {
        return ResponseEntity.ok(screenService.getScreenById(id));
    }

    @DeleteMapping("/screens/{id}")
    public ResponseEntity<Void> deleteScreen(@PathVariable Long id) {
        screenService.deleteScreen(id);
        return ResponseEntity.noContent().build();
    }
}
