package com.moviebooking.movie_booking_backend.repository;


import com.moviebooking.movie_booking_backend.entity.Payment;
import com.moviebooking.movie_booking_backend.entity.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment,Long> {

    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);
    Optional<Payment> findFirstByBookingIdAndStatusOrderByIdDesc(Long bookingId, PaymentStatus status);
    Optional<Payment> findFirstByBookingIdAndStatusInOrderByIdDesc(Long bookingId, Collection<PaymentStatus> statuses);
    boolean existsByBookingId(Long bookingId);
    Optional<Payment> findFirstByBookingIdOrderByIdDesc(Long bookingId);

    @Query("SELECT SUM(p.amount) FROM Payment p WHERE p.status = :status")
    BigDecimal sumAmountByStatus(@Param("status") PaymentStatus status);

    @Query("""
        SELECT p FROM Payment p
        WHERE p.status IN :statuses
          AND (LOWER(p.razorpayOrderId) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(COALESCE(p.razorpayPaymentId, '')) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(p.booking.reference) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(p.booking.user.email) LIKE LOWER(CONCAT('%', :search, '%')))
        """)
    Page<Payment> searchPayments(@Param("statuses") Collection<PaymentStatus> statuses,
                                 @Param("search") String search,
                                 Pageable pageable);
}
