package com.moviebooking.movie_booking_backend.service_impl;


import com.moviebooking.movie_booking_backend.dto.PageResponse;
import com.moviebooking.movie_booking_backend.dto.ShowRequest;
import com.moviebooking.movie_booking_backend.dto.ShowResponse;
import com.moviebooking.movie_booking_backend.entity.Cinema;
import com.moviebooking.movie_booking_backend.entity.Movie;
import com.moviebooking.movie_booking_backend.entity.Screen;
import com.moviebooking.movie_booking_backend.entity.Show;
import com.moviebooking.movie_booking_backend.exception.BadRequestException;
import com.moviebooking.movie_booking_backend.exception.ConflictException;
import com.moviebooking.movie_booking_backend.exception.ResourceNotFoundException;
import com.moviebooking.movie_booking_backend.repository.*;
import com.moviebooking.movie_booking_backend.service.ShowService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ShowServiceImpl implements ShowService {

    private static final int CLEANING_BUFFER_MINUTES =15;

    private final ShowRepository showRepository;
    private final MovieRepository movieRepository;
    private final ScreenRepository screenRepository;
    private final SeatRepository seatRepository;
    private final BookingRepository bookingRepository;
    @Override
    @Transactional
    public ShowResponse createShow(ShowRequest request) {
        Movie movie = movieRepository.findById(request.getMovieId())
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found with id: " + request.getMovieId()));
        Screen screen = screenRepository.findById(request.getScreenId())
                .orElseThrow(() -> new ResourceNotFoundException("Screen not found with id: " + request.getScreenId()));

        if (!seatRepository.existsByScreenId(screen.getId())) {
            throw new BadRequestException("This screen has no seats yet. Generate a seat layout first.");
        }

        LocalDateTime start = request.getStartTime();
        LocalDateTime end = start.plusMinutes(movie.getDurationMinutes() + CLEANING_BUFFER_MINUTES);

        if (showRepository.existsByScreenIdAndStartTimeLessThanAndEndTimeGreaterThan(screen.getId(), end, start)) {
            throw new ConflictException("Another show is already scheduled on this screen during that time");
        }

        Show show = new Show();
        show.setMovie(movie);
        show.setScreen(screen);
        show.setStartTime(start);
        show.setEndTime(end);
        show.setPrice(request.getPrice());

        return mapToResponse(showRepository.save(show));
    }

    @Override
    @Transactional(readOnly = true)
    public ShowResponse getShowById(Long id) {
        return mapToResponse(findShowOrThrow(id));
    }
    @Override
    @Transactional(readOnly = true)
    public PageResponse<ShowResponse> searchAdminShows(boolean upcomingOnly, String search, int page, int size) {
        LocalDateTime from = upcomingOnly ? LocalDateTime.now() : LocalDateTime.of(2000, 1, 1, 0, 0);
        Sort sort = upcomingOnly ? Sort.by("startTime").ascending() : Sort.by("startTime").descending();
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50), sort);

        return PageResponse.from(showRepository.searchShows(from, search.trim(), pageable).map(this::mapToResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShowResponse> searchShows(Long movieId, String city, LocalDate date) {
        LocalDate day = (date == null) ? LocalDate.now() : date;
        LocalDateTime from = day.atStartOfDay();
        LocalDateTime to = day.atTime(LocalTime.MAX);

        // for today, hide shows that have already started
        if (day.equals(LocalDate.now())) {
            from = LocalDateTime.now();
        }

        List<Show> shows = (city == null || city.isBlank())
                ? showRepository.findByMovieIdAndStartTimeBetweenOrderByStartTime(movieId, from, to)
                : showRepository.findByMovieIdAndScreenCinemaCityIgnoreCaseAndStartTimeBetweenOrderByStartTime(movieId, city, from, to);

        return shows.stream().map(this::mapToResponse).toList();
    }

    @Override
    @Transactional
    public void deleteShow(Long id) {
        Show show = findShowOrThrow(id);
        if (bookingRepository.existsByShowId(id)) {
            throw new ConflictException("This show already has bookings and cannot be deleted");
        }
        showRepository.delete(show);
    }

    private Show findShowOrThrow(Long id) {
        return showRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Show not found with id: " + id));
    }

    private ShowResponse mapToResponse(Show show) {
        Screen screen = show.getScreen();
        Cinema cinema = screen.getCinema();
        return new ShowResponse(
                show.getId(),
                show.getMovie().getId(),
                show.getMovie().getTitle(),
                screen.getId(),
                screen.getName(),
                cinema.getId(),
                cinema.getName(),
                cinema.getCity(),
                show.getStartTime(),
                show.getEndTime(),
                show.getPrice()
        );
    }
}
