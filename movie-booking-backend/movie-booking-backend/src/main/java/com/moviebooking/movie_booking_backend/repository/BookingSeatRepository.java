package com.moviebooking.movie_booking_backend.repository;


import com.moviebooking.movie_booking_backend.entity.Booking;
import com.moviebooking.movie_booking_backend.entity.BookingSeat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface BookingSeatRepository extends JpaRepository<BookingSeat,Long> {
    List<BookingSeat> findByShowIdAndSeatIdInAndActiveTrue(Long showId, Collection<Long> seatIds);
    @Query("SELECT bs FROM BookingSeat bs JOIN FETCH bs.booking " +
            "WHERE bs.show.id = :showId AND bs.active = true")
    List<BookingSeat> findActiveByShowId(@Param("showId") Long showId);
}
