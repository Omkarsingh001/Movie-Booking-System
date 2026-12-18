package com.moviebooking.movie_booking_backend.repository;


import com.moviebooking.movie_booking_backend.entity.Cinema;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CinemaRepository extends JpaRepository<Cinema,Long> {

    List<Cinema> findByCityIgnoreCase(String city);

}
