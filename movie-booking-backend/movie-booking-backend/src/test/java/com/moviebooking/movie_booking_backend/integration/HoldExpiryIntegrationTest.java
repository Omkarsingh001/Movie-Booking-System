package com.moviebooking.movie_booking_backend.integration;

import com.moviebooking.movie_booking_backend.entity.*;
import com.moviebooking.movie_booking_backend.dto.*;
import com.moviebooking.movie_booking_backend.exception.BadRequestException;
import com.moviebooking.movie_booking_backend.exception.ConflictException;
import com.moviebooking.movie_booking_backend.repository.*;

import com.moviebooking.movie_booking_backend.service.BookingService;
import com.moviebooking.movie_booking_backend.service.SeatService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

class HoldExpiryIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    BookingService bookingService;
    @Autowired
    SeatService seatService;

    private SeatStatus statusOf(Long showId, Long seatId) {
        return seatService.getSeatsForShow(showId).stream()
                .filter(seat -> seat.getSeatId().equals(seatId))
                .findFirst()
                .orElseThrow()
                .getStatus();
    }

    @Test
    void anExpiredHoldDoesNotBlockAnotherCustomer() {
        TestShow data = createShow(2, 5, inDays(2));
        Long showId = data.show().getId();
        Long seatId = data.seats().get(0).getId();
        User a = createUser("a@test.com", Role.USER);
        User b = createUser("b@test.com", Role.USER);

        BookingResponse first = bookingService.createHold(a.getId(), holdRequest(showId, seatId));

        // while A's hold is alive, B cannot take the seat
        assertThatThrownBy(() -> bookingService.createHold(b.getId(), holdRequest(showId, seatId)))
                .isInstanceOf(ConflictException.class);

        forceHoldExpiry(first.getId());

        BookingResponse second = bookingService.createHold(b.getId(), holdRequest(showId, seatId));

        assertThat(second.getStatus()).isEqualTo(BookingStatus.PENDING);
        assertThat(bookingRepository.findById(first.getId()).orElseThrow().getStatus())
                .isEqualTo(BookingStatus.EXPIRED);
        assertThat(bookingSeatRepository.findByShowIdAndSeatIdInAndActiveTrue(showId, List.of(seatId)))
                .hasSize(1);
    }

    @Test
    void theSeatMapShowsAnExpiredHoldAsAvailableEvenBeforeCleanupRuns() {
        TestShow data = createShow(2, 5, inDays(2));
        Long showId = data.show().getId();
        Long seatId = data.seats().get(0).getId();
        User a = createUser("a@test.com", Role.USER);

        BookingResponse hold = bookingService.createHold(a.getId(), holdRequest(showId, seatId));
        assertThat(statusOf(showId, seatId)).isEqualTo(SeatStatus.HELD);

        forceHoldExpiry(hold.getId());
        assertThat(statusOf(showId, seatId)).isEqualTo(SeatStatus.AVAILABLE);
    }

    @Test
    void theCleanupJobReleasesExpiredHolds() {
        TestShow data = createShow(2, 5, inDays(2));
        Long showId = data.show().getId();
        Long seatId = data.seats().get(0).getId();
        User a = createUser("a@test.com", Role.USER);

        BookingResponse hold = bookingService.createHold(a.getId(), holdRequest(showId, seatId));
        forceHoldExpiry(hold.getId());

        int released = bookingService.expireStaleHolds();

        assertThat(released).isEqualTo(1);
        assertThat(bookingRepository.findById(hold.getId()).orElseThrow().getStatus())
                .isEqualTo(BookingStatus.EXPIRED);
        assertThat(bookingSeatRepository.findByShowIdAndSeatIdInAndActiveTrue(showId, List.of(seatId)))
                .isEmpty();
    }

    @Test
    void choosingAgainReleasesThePreviousHold() {
        TestShow data = createShow(2, 5, inDays(2));
        Long showId = data.show().getId();
        Long seat1 = data.seats().get(0).getId();
        Long seat2 = data.seats().get(1).getId();
        User a = createUser("a@test.com", Role.USER);

        BookingResponse first = bookingService.createHold(a.getId(), holdRequest(showId, seat1));
        bookingService.createHold(a.getId(), holdRequest(showId, seat2));

        assertThat(bookingRepository.findById(first.getId()).orElseThrow().getStatus())
                .isEqualTo(BookingStatus.RELEASED);
        assertThat(statusOf(showId, seat1)).isEqualTo(SeatStatus.AVAILABLE);
        assertThat(statusOf(showId, seat2)).isEqualTo(SeatStatus.HELD);
    }

    @Test
    void seatsCannotBeHeldForAShowThatAlreadyStarted() {
        TestShow data = createShow(1, 3, LocalDateTime.now().minusHours(1));
        User a = createUser("a@test.com", Role.USER);

        assertThatThrownBy(() -> bookingService.createHold(
                a.getId(), holdRequest(data.show().getId(), data.seats().get(0).getId())))
                .isInstanceOf(BadRequestException.class);
    }
}
