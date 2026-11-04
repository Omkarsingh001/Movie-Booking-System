package com.moviebooking.movie_booking_backend.repository;

import com.moviebooking.movie_booking_backend.entity.Show;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ShowRepository extends JpaRepository<Show, Long> {

    // overlap check: existing.start < newEnd AND existing.end > newStart
    boolean existsByScreenIdAndStartTimeLessThanAndEndTimeGreaterThan(
            Long screenId, LocalDateTime newEnd, LocalDateTime newStart);

    List<Show> findByMovieIdAndStartTimeBetweenOrderByStartTime(
            Long movieId, LocalDateTime from, LocalDateTime to);

    List<Show> findByMovieIdAndScreenCinemaCityIgnoreCaseAndStartTimeBetweenOrderByStartTime(
            Long movieId, String city, LocalDateTime from, LocalDateTime to);
}
