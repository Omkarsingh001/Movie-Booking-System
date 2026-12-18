
package com.moviebooking.movie_booking_backend.service_impl;

import com.moviebooking.movie_booking_backend.dto.BookingResponse;
import com.moviebooking.movie_booking_backend.dto.HoldRequest;

import com.moviebooking.movie_booking_backend.entity.*;

import com.moviebooking.movie_booking_backend.exception.BadRequestException;
import com.moviebooking.movie_booking_backend.exception.ConflictException;
import com.moviebooking.movie_booking_backend.exception.PaymentGatewayException;
import com.moviebooking.movie_booking_backend.exception.ResourceNotFoundException;

import com.moviebooking.movie_booking_backend.repository.*;
import com.moviebooking.movie_booking_backend.service.PaymentService;
import com.moviebooking.movie_booking_backend.service.PriceCalculator;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceImplTest {

    @Mock
    private BookingRepository bookingRepository;
    @Mock private BookingSeatRepository bookingSeatRepository;
    @Mock private UserRepository userRepository;
    @Mock private ShowRepository showRepository;
    @Mock private SeatRepository seatRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private PriceCalculator priceCalculator;
    @Mock private PaymentService paymentService;

    @InjectMocks
    private BookingServiceImpl bookingService;

    // builds a confirmed booking with one locked seat for a show starting at showStart
    private Booking confirmedBooking(LocalDateTime showStart) {
        Movie movie = new Movie();
        movie.setId(1L);
        movie.setTitle("Inception");

        Cinema cinema = new Cinema();
        cinema.setId(1L);
        cinema.setName("PVR");

        Screen screen = new Screen();
        screen.setId(1L);
        screen.setName("Screen 1");
        screen.setCinema(cinema);

        Show show = new Show();
        show.setId(1L);
        show.setMovie(movie);
        show.setScreen(screen);
        show.setStartTime(showStart);

        Seat seat = new Seat();
        seat.setId(1L);
        seat.setRowLabel("A");
        seat.setSeatNumber(1);
        seat.setSeatType(SeatType.REGULAR);

        Booking booking = new Booking();
        booking.setId(10L);
        booking.setReference("CBTEST0001");
        booking.setShow(show);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setTotalAmount(new BigDecimal("250.00"));
        booking.setHoldExpiresAt(LocalDateTime.now().minusHours(1));

        BookingSeat bookingSeat = new BookingSeat();
        bookingSeat.setBooking(booking);
        bookingSeat.setShow(show);
        bookingSeat.setSeat(seat);
        bookingSeat.setPrice(new BigDecimal("250.00"));
        booking.getSeats().add(bookingSeat);

        return booking;
    }

    @Test
    void cancellingFarEnoughAheadRefundsAndReleasesTheSeats() {
        Booking booking = confirmedBooking(LocalDateTime.now().plusHours(5));
        when(bookingRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(booking));

        BookingResponse response = bookingService.cancelBooking(10L, 1L);

        assertThat(response.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(booking.getSeats().get(0).getActive()).isNull();   // lock released
        verify(paymentService).refundBookingPayment(booking);
    }

    @Test
    void cancellingInsideTheTwoHourWindowIsRejected() {
        Booking booking = confirmedBooking(LocalDateTime.now().plusHours(1));
        when(bookingRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.cancelBooking(10L, 1L))
                .isInstanceOf(ConflictException.class);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(booking.getSeats().get(0).getActive()).isTrue();
        verify(paymentService, never()).refundBookingPayment(any());
    }

    @Test
    void ifTheRefundFailsTheBookingStaysConfirmedAndSeatsStayLocked() {
        Booking booking = confirmedBooking(LocalDateTime.now().plusHours(5));
        when(bookingRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(booking));
        doThrow(new PaymentGatewayException("Razorpay is down"))
                .when(paymentService).refundBookingPayment(booking);

        assertThatThrownBy(() -> bookingService.cancelBooking(10L, 1L))
                .isInstanceOf(PaymentGatewayException.class);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(booking.getSeats().get(0).getActive()).isTrue();
    }

    @Test
    void onlyConfirmedBookingsCanBeCancelled() {
        Booking booking = confirmedBooking(LocalDateTime.now().plusHours(5));
        booking.setStatus(BookingStatus.PENDING);
        when(bookingRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.cancelBooking(10L, 1L))
                .isInstanceOf(ConflictException.class);

        verify(paymentService, never()).refundBookingPayment(any());
    }

    @Test
    void anotherUsersBookingLooksLikeItDoesNotExist() {
        when(bookingRepository.findByIdAndUserId(10L, 2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookingService.cancelBooking(10L, 2L))
                .isInstanceOf(ResourceNotFoundException.class);

        verifyNoInteractions(paymentService);
    }

    @Test
    void holdRejectsTheSameSeatSelectedTwice() {
        HoldRequest request = new HoldRequest();
        request.setShowId(1L);
        request.setSeatIds(List.of(5L, 5L));

        assertThatThrownBy(() -> bookingService.createHold(1L, request))
                .isInstanceOf(BadRequestException.class);

        verifyNoInteractions(bookingRepository, bookingSeatRepository);
    }

    @Test
    void holdRejectsAShowThatHasAlreadyStarted() {
        Booking template = confirmedBooking(LocalDateTime.now().minusHours(1));
        when(userRepository.findById(1L)).thenReturn(Optional.of(new User()));
        when(showRepository.findById(1L)).thenReturn(Optional.of(template.getShow()));

        HoldRequest request = new HoldRequest();
        request.setShowId(1L);
        request.setSeatIds(List.of(1L));

        assertThatThrownBy(() -> bookingService.createHold(1L, request))
                .isInstanceOf(BadRequestException.class);

        verify(bookingRepository, never()).saveAndFlush(any());
    }
}
