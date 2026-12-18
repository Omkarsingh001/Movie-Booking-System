package com.moviebooking.movie_booking_backend.repository;

import com.moviebooking.movie_booking_backend.entity.Booking;
import com.moviebooking.movie_booking_backend.entity.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import org.springframework.data.domain.Pageable;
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
    long countByStatus(BookingStatus status);

    boolean existsByShowId(Long showId);

    @Query("""
        SELECT b FROM Booking b
        WHERE b.status IN :statuses
          AND (LOWER(b.reference) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(b.user.email) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(b.user.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(b.show.movie.title) LIKE LOWER(CONCAT('%', :search, '%')))
        """)
    Page<Booking> searchBookings(@Param("statuses") Collection<BookingStatus> statuses,
                                 @Param("search") String search,
                                 Pageable pageable);
}
