package com.moviebooking.movie_booking_backend.repository;

import com.moviebooking.movie_booking_backend.entity.Booking;
import com.moviebooking.movie_booking_backend.entity.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.awt.print.Book;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;


@Repository
public interface BookingRepository extends JpaRepository<Booking,Long> {
    Optional<Booking> findByIdAndUserId(Long id,Long userId);
    List<Booking> findByUserIdAndShowIdAndStatus(Long userId, Long showId, BookingStatus status);
    List<Booking> findByStatusAndHoldExpiresAtBefore(BookingStatus status, LocalDateTime time);

    List<Booking> findByUserIdAndStatusInOrderByCreatedAtDesc(Long userId, Collection<BookingStatus> statuses);
}
