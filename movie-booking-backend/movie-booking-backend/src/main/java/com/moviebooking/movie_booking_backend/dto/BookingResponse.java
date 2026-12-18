
package com.moviebooking.movie_booking_backend.dto;

import com.moviebooking.movie_booking_backend.entity.BookingStatus;
import com.moviebooking.movie_booking_backend.entity.PaymentStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class BookingResponse {

    private Long id;
    private String reference;
    private BookingStatus status;
    private Long showId;
    private String movieTitle;
    private String cinemaName;
    private LocalDateTime showStartTime;
    private List<BookingSeatResponse> seats;
    private BigDecimal totalAmount;
    private LocalDateTime holdExpiresAt;
    private long secondsRemaining;
    private LocalDateTime createdAt;
    private String screenName;
    private boolean cancellable;
    private PaymentStatus paymentStatus;
    private BigDecimal refundedAmount;
}
