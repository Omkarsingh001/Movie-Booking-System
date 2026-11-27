package com.moviebooking.movie_booking_backend.repository;

import com.moviebooking.movie_booking_backend.entity.Role;
import com.moviebooking.movie_booking_backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);

    long countByRole(Role role);
}

