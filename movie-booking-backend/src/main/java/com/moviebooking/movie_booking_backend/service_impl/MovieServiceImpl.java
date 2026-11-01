package com.moviebooking.movie_booking_backend.service_impl;


import com.moviebooking.movie_booking_backend.dto.MovieRequest;
import com.moviebooking.movie_booking_backend.dto.MovieResponse;
import com.moviebooking.movie_booking_backend.entity.Movie;
import com.moviebooking.movie_booking_backend.exception.ResourceNotFoundException;
import com.moviebooking.movie_booking_backend.repository.MovieRepository;
import com.moviebooking.movie_booking_backend.service.MovieService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MovieServiceImpl implements MovieService {

    private final MovieRepository movieRepository;

    @Override
    public MovieResponse createMovie(MovieRequest request){
        Movie movie = new Movie();
        movie.setTitle(request.getTitle());
        movie.setDescription(request.getDescription());
        movie.setGenre(request.getGenre());
        movie.setLanguage(request.getLanguage());
        movie.setDurationMinutes(request.getDurationMinutes());
        movie.setReleaseDate(request.getReleaseDate());
        movie.setPosterUrl(request.getPosterUrl());

        Movie saved=movieRepository.save(movie);
        return mapToResponse(saved);
    }

    @Override
    public MovieResponse getMovieById(Long id) {
        Movie movie=movieRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found with id: "+id));
        return mapToResponse(movie);
    }

    @Override
    public List<MovieResponse> getAllMovies() {
        return movieRepository.findAll()
                .stream().map(this::mapToResponse).toList();
    }

    @Override
    public MovieResponse updateMovie(Long id, MovieRequest request) {
        Movie movie=movieRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found with id: "+id));
        movie.setTitle(request.getTitle());
        movie.setDescription(request.getDescription());
        movie.setGenre(request.getGenre());
        movie.setLanguage(request.getLanguage());
        movie.setDurationMinutes(request.getDurationMinutes());
        movie.setReleaseDate(request.getReleaseDate());
        movie.setPosterUrl(request.getPosterUrl());

        Movie updated = movieRepository.save(movie);
        return mapToResponse(updated);
    }

    @Override
    public void deleteMovie(Long id) {
        Movie movie =movieRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found with id: "+ id));
        movieRepository.delete(movie);

    }

    private MovieResponse mapToResponse(Movie movie) {
        return new MovieResponse(
                movie.getId(),
                movie.getTitle(),
                movie.getDescription(),
                movie.getGenre(),
                movie.getLanguage(),
                movie.getDurationMinutes(),
                movie.getReleaseDate(),
                movie.getPosterUrl()
        );
    }
}
