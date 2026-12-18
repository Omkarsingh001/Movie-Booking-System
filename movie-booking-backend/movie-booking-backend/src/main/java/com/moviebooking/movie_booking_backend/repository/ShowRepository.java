package com.moviebooking.movie_booking_backend.repository;

import com.moviebooking.movie_booking_backend.entity.Show;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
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

    long countByStartTimeAfter(LocalDateTime time);

    @Query("""
        SELECT s FROM Show s
        WHERE s.startTime >= :from
          AND (LOWER(s.movie.title) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(s.screen.cinema.name) LIKE LOWER(CONCAT('%', :search, '%')))
        """)
    Page<Show> searchShows(@Param("from") LocalDateTime from,
                           @Param("search") String search,
                           Pageable pageable);
}
