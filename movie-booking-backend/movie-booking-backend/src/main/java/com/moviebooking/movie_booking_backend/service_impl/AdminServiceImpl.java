
package com.moviebooking.movie_booking_backend.service_impl;

import com.moviebooking.movie_booking_backend.dto.AdminBookingResponse;
import com.moviebooking.movie_booking_backend.dto.AdminPaymentResponse;
import com.moviebooking.movie_booking_backend.dto.AdminStatsResponse;
import com.moviebooking.movie_booking_backend.dto.PageResponse;
import com.moviebooking.movie_booking_backend.entity.*;
import com.moviebooking.movie_booking_backend.repository.*;
import com.moviebooking.movie_booking_backend.service.AdminService;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private static final int MAX_PAGE_SIZE = 50;

    private final MovieRepository movieRepository;
    private final CinemaRepository cinemaRepository;
    private final ScreenRepository screenRepository;
    private final ShowRepository showRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public AdminStatsResponse getStats() {

        return new AdminStatsResponse(
                movieRepository.count(),
                cinemaRepository.count(),
                screenRepository.count(),
                showRepository.countByStartTimeAfter(LocalDateTime.now()),
                bookingRepository.countByStatus(BookingStatus.CONFIRMED),
                userRepository.countByRole(Role.USER),
                nonNull(paymentRepository.sumAmountByStatus(PaymentStatus.PAID)),
                nonNull(paymentRepository.sumAmountByStatus(PaymentStatus.REFUNDED))
        );
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AdminBookingResponse> searchBookings(
            BookingStatus status,
            String search,
            int page,
            int size) {

        Collection<BookingStatus> statuses = (status == null)
                ? List.of(BookingStatus.values())
                : List.of(status);

        Page<Booking> result = bookingRepository.searchBookings(
                statuses,
                search.trim(),
                newestFirst(page, size)
        );

        return PageResponse.from(result.map(this::toAdminBooking));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AdminPaymentResponse> searchPayments(
            PaymentStatus status,
            String search,
            int page,
            int size) {

        Collection<PaymentStatus> statuses = (status == null)
                ? List.of(PaymentStatus.values())
                : List.of(status);

        Page<Payment> result = paymentRepository.searchPayments(
                statuses,
                search.trim(),
                newestFirst(page, size)
        );

        return PageResponse.from(result.map(this::toAdminPayment));
    }

    // Helper method for pagination and sorting
    private Pageable newestFirst(int page, int size) {

        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);

        return PageRequest.of(
                Math.max(page, 0),
                safeSize,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")
                )
        );
    }

    private BigDecimal nonNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private AdminBookingResponse toAdminBooking(Booking booking) {

        Show show = booking.getShow();

        String seats = booking.getSeats().stream()
                .sorted(
                        Comparator.comparing(
                                (BookingSeat bs) -> bs.getSeat().getRowLabel()
                        ).thenComparing(
                                bs -> bs.getSeat().getSeatNumber()
                        )
                )
                .map(bs -> bs.getSeat().getRowLabel()
                        + bs.getSeat().getSeatNumber())
                .collect(Collectors.joining(", "));

        PaymentStatus paymentStatus = paymentRepository
                .findFirstByBookingIdOrderByIdDesc(booking.getId())
                .map(Payment::getStatus)
                .orElse(null);

        return new AdminBookingResponse(
                booking.getId(),
                booking.getReference(),
                booking.getStatus(),
                booking.getUser().getFullName(),
                booking.getUser().getEmail(),
                show.getMovie().getTitle(),
                show.getScreen().getCinema().getName(),
                show.getScreen().getName(),
                show.getStartTime(),
                seats,
                booking.getSeats().size(),
                booking.getTotalAmount(),
                paymentStatus,
                booking.getCreatedAt()
        );
    }

    private AdminPaymentResponse toAdminPayment(Payment payment) {

        Booking booking = payment.getBooking();

        return new AdminPaymentResponse(
                payment.getId(),
                booking.getId(),
                booking.getReference(),
                booking.getUser().getEmail(),
                payment.getRazorpayOrderId(),
                payment.getRazorpayPaymentId(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getStatus(),
                payment.getFailureReason(),
                payment.getCreatedAt(),
                payment.getPaidAt(),
                payment.getRefundedAt()
        );
    }
}
