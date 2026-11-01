package com.moviebooking.movie_booking_backend.service;

import com.moviebooking.movie_booking_backend.dto.MovieRequest;
import com.moviebooking.movie_booking_backend.dto.MovieResponse;

import java.util.List;

public interface MovieService {
    MovieResponse createMovie(MovieRequest request);
    MovieResponse getMovieById(Long id);

    List<MovieResponse> getAllMovies();

    MovieResponse updateMovie(Long id, MovieRequest request);

    void deleteMovie(Long id);




}
