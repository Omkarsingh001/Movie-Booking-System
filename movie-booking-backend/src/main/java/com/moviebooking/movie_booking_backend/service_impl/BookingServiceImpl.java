package com.moviebooking.movie_booking_backend.service_impl;


import com.moviebooking.movie_booking_backend.dto.BookingResponse;
import com.moviebooking.movie_booking_backend.dto.BookingSeatResponse;
import com.moviebooking.movie_booking_backend.dto.HoldRequest;
import com.moviebooking.movie_booking_backend.entity.*;
import com.moviebooking.movie_booking_backend.exception.BadRequestException;
import com.moviebooking.movie_booking_backend.exception.ConflictException;
import com.moviebooking.movie_booking_backend.exception.ResourceNotFoundException;
import com.moviebooking.movie_booking_backend.repository.*;
import com.moviebooking.movie_booking_backend.service.BookingService;
import com.moviebooking.movie_booking_backend.service.PaymentService;
import com.moviebooking.movie_booking_backend.service.PriceCalculator;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

    private static final long CANCELLATION_CUTOFF_HOURS = 2;

    private final BookingRepository bookingRepository;
    private final BookingSeatRepository bookingSeatRepository;
    private final UserRepository userRepository;
    private final ShowRepository showRepository;
    private final SeatRepository seatRepository;
    private final PaymentRepository paymentRepository;
    private final PriceCalculator priceCalculator;
    private final PaymentService paymentService;

    @Value("${app.booking.hold-minutes}")
    private long holdMinutes;

    @Override
    @Transactional
    public BookingResponse createHold(Long userId, HoldRequest request) {
        List<Long> seatIds = request.getSeatIds();
        if (new HashSet<>(seatIds).size() != seatIds.size()) {
            throw new BadRequestException("The same seat was selected more than once");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Show show = showRepository.findById(request.getShowId())
                .orElseThrow(() -> new ResourceNotFoundException("Show not found with id: " + request.getShowId()));

        LocalDateTime now = LocalDateTime.now();
        if (!show.getStartTime().isAfter(now)) {
            throw new BadRequestException("This show has already started");
        }

        List<Seat> seats = seatRepository.findAllById(seatIds);
        boolean valid = seats.size() == seatIds.size()
                && seats.stream().allMatch(s -> s.getScreen().getId().equals(show.getScreen().getId()));
        if (!valid) {
            throw new BadRequestException("Invalid seat selection for this show");
        }

        // 1) the user is choosing again: free their previous hold on this show
        bookingRepository.findByUserIdAndShowIdAndStatus(userId, show.getId(), BookingStatus.PENDING)
                .forEach(b -> releaseBooking(b, BookingStatus.RELEASED));

        // 2) free holds on the requested seats that have already timed out
        for (BookingSeat bs : bookingSeatRepository.findByShowIdAndSeatIdInAndActiveTrue(show.getId(), seatIds)) {
            Booking other = bs.getBooking();
            if (other.getStatus() == BookingStatus.PENDING && !other.getHoldExpiresAt().isAfter(now)) {
                releaseBooking(other, BookingStatus.EXPIRED);
            }
        }

        // Hibernate runs INSERT statements before UPDATE statements, so flush the releases first
        bookingRepository.flush();

        // 3) anything still locked belongs to someone else
        List<BookingSeat> taken = bookingSeatRepository.findByShowIdAndSeatIdInAndActiveTrue(show.getId(), seatIds);
        if (!taken.isEmpty()) {
            String labels = taken.stream()
                    .map(bs -> bs.getSeat().getRowLabel() + bs.getSeat().getSeatNumber())
                    .sorted()
                    .collect(Collectors.joining(", "));
            throw new ConflictException("Seat(s) " + labels + " are no longer available");
        }

        // 4) create the hold; the total is calculated here, never taken from the client
        Booking booking = new Booking();
        booking.setReference(generateReference());
        booking.setUser(user);
        booking.setShow(show);
        booking.setStatus(BookingStatus.PENDING);
        booking.setHoldExpiresAt(now.plusMinutes(holdMinutes));

        BigDecimal total = BigDecimal.ZERO;
        for (Seat seat : seats) {
            BigDecimal price = priceCalculator.seatPrice(show.getPrice(), seat.getSeatType());

            BookingSeat bookingSeat = new BookingSeat();
            bookingSeat.setBooking(booking);
            bookingSeat.setShow(show);
            bookingSeat.setSeat(seat);
            bookingSeat.setPrice(price);

            booking.getSeats().add(bookingSeat);
            total = total.add(price);
        }
        booking.setTotalAmount(total);

        try {
            bookingRepository.saveAndFlush(booking);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("Some of these seats were just taken by someone else. Please choose different seats.");
        }

        return mapToResponse(booking);
    }

    @Override
    @Transactional(readOnly = true)
    public BookingResponse getBooking(Long bookingId, Long userId) {
        return mapToResponse(findOwnedBooking(bookingId, userId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> getMyBookings(Long userId) {
        return bookingRepository
                .findByUserIdAndStatusInOrderByCreatedAtDesc(
                        userId, List.of(BookingStatus.CONFIRMED, BookingStatus.CANCELLED))
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public void releaseHold(Long bookingId, Long userId) {
        Booking booking = findOwnedBooking(bookingId, userId);
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new ConflictException("Only a pending hold can be released");
        }
        releaseBooking(booking, BookingStatus.RELEASED);
    }

    @Override
    @Transactional
    public BookingResponse cancelBooking(Long bookingId, Long userId) {
        Booking booking = findOwnedBooking(bookingId, userId);

        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new ConflictException("Only confirmed bookings can be cancelled");
        }
        if (!isCancellable(booking, LocalDateTime.now())) {
            throw new ConflictException(
                    "Bookings can only be cancelled up to " + CANCELLATION_CUTOFF_HOURS + " hours before the show");
        }

        // refund first: if Razorpay refuses, this whole transaction rolls back and nothing changes
        paymentService.refundBookingPayment(booking);
        releaseBooking(booking, BookingStatus.CANCELLED);

        return mapToResponse(booking);
    }

    @Override
    @Transactional
    public int expireStaleHolds() {
        List<Booking> stale = bookingRepository
                .findByStatusAndHoldExpiresAtBefore(BookingStatus.PENDING, LocalDateTime.now());
        stale.forEach(b -> releaseBooking(b, BookingStatus.EXPIRED));
        return stale.size();
    }

    // ---------- helpers ----------

    private Booking findOwnedBooking(Long bookingId, Long userId) {
        return bookingRepository.findByIdAndUserId(bookingId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));
    }

    // setting active to null frees the seats (and the unique constraint)
    private void releaseBooking(Booking booking, BookingStatus newStatus) {
        booking.setStatus(newStatus);
        booking.getSeats().forEach(bs -> bs.setActive(null));
    }

    private boolean isCancellable(Booking booking, LocalDateTime now) {
        return booking.getStatus() == BookingStatus.CONFIRMED
                && booking.getShow().getStartTime().isAfter(now.plusHours(CANCELLATION_CUTOFF_HOURS));
    }

    private String generateReference() {
        return "CB" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }

    private BookingResponse mapToResponse(Booking booking) {
        LocalDateTime now = LocalDateTime.now();
        Show show = booking.getShow();

        BookingStatus status = booking.getStatus();
        if (status == BookingStatus.PENDING && !booking.getHoldExpiresAt().isAfter(now)) {
            status = BookingStatus.EXPIRED;
        }
        long secondsRemaining = (status == BookingStatus.PENDING)
                ? Math.max(0, Duration.between(now, booking.getHoldExpiresAt()).getSeconds())
                : 0;

        List<BookingSeatResponse> seatResponses = booking.getSeats().stream()
                .sorted(Comparator.comparing((BookingSeat bs) -> bs.getSeat().getRowLabel())
                        .thenComparing(bs -> bs.getSeat().getSeatNumber()))
                .map(bs -> new BookingSeatResponse(
                        bs.getSeat().getId(),
                        bs.getSeat().getRowLabel(),
                        bs.getSeat().getSeatNumber(),
                        bs.getSeat().getSeatType(),
                        bs.getPrice()))
                .toList();

        Optional<Payment> payment = paymentRepository.findFirstByBookingIdAndStatusInOrderByIdDesc(
                booking.getId(), List.of(PaymentStatus.PAID, PaymentStatus.REFUNDED));
        PaymentStatus paymentStatus = payment.map(Payment::getStatus).orElse(null);
        BigDecimal refunded = payment
                .filter(p -> p.getStatus() == PaymentStatus.REFUNDED)
                .map(Payment::getAmount)
                .orElse(null);

        return new BookingResponse(
                booking.getId(),
                booking.getReference(),
                status,
                show.getId(),
                show.getMovie().getTitle(),
                show.getScreen().getCinema().getName(),
                show.getScreen().getName(),
                show.getStartTime(),
                seatResponses,
                booking.getTotalAmount(),
                booking.getHoldExpiresAt(),
                secondsRemaining,
                booking.getCreatedAt(),
                isCancellable(booking, now),
                paymentStatus,
                refunded
        );
    }
}
