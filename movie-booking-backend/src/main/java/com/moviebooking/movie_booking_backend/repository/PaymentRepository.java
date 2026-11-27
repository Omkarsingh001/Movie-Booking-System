package com.moviebooking.movie_booking_backend.repository;


import com.moviebooking.movie_booking_backend.entity.Payment;
import com.moviebooking.movie_booking_backend.entity.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment,Long> {

    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);
    Optional<Payment> findFirstByBookingIdAndStatusOrderByIdDesc(Long bookingId, PaymentStatus status);
    Optional<Payment> findFirstByBookingIdAndStatusInOrderByIdDesc(Long bookingId, Collection<PaymentStatus> statuses);
    boolean existsByBookingId(Long bookingId);
}
