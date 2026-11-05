package com.moviebooking.movie_booking_backend.security;

import com.moviebooking.movie_booking_backend.dto.AuthResponse;
import com.moviebooking.movie_booking_backend.dto.LoginRequest;
import com.moviebooking.movie_booking_backend.dto.RegisterRequest;
import com.moviebooking.movie_booking_backend.dto.UserResponse;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    UserResponse getCurrentUser(Long userId);
}
