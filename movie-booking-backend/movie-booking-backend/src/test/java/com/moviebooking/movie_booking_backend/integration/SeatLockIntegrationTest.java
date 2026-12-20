package com.moviebooking.movie_booking_backend.integration;

import com.moviebooking.movie_booking_backend.entity.*;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SeatLockIntegrationTest extends AbstractIntegrationTest {

    @Test
    void theSameSeatCannotBeLockedTwiceForOneShow() {
        TestShow data = createShow(1, 3, inDays(2));
        Seat seat = data.seats().get(0);
        User a = createUser("a@test.com", Role.USER);
        User b = createUser("b@test.com", Role.USER);

        lockSeat(a, data.show(), seat, BookingStatus.PENDING);

        assertThatThrownBy(() -> lockSeat(b, data.show(), seat, BookingStatus.PENDING))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void aReleasedSeatCanBeLockedAgainAndHistoryIsKept() {
        TestShow data = createShow(1, 3, inDays(2));
        Seat seat = data.seats().get(0);
        User a = createUser("a@test.com", Role.USER);
        User b = createUser("b@test.com", Role.USER);

        lockSeat(a, data.show(), seat, BookingStatus.PENDING);

        BookingSeat first = bookingSeatRepository.findAll().get(0);
        first.setActive(null);                       // release the lock
        bookingSeatRepository.saveAndFlush(first);

        lockSeat(b, data.show(), seat, BookingStatus.PENDING);   // must not throw

        assertThat(bookingSeatRepository.count()).isEqualTo(2);   // both rows kept
        assertThat(bookingSeatRepository
                .findByShowIdAndSeatIdInAndActiveTrue(data.show().getId(), List.of(seat.getId())))
                .hasSize(1);
    }

    @Test
    void theSameSeatCanBeLockedForDifferentShows() {
        TestShow data = createShow(1, 3, inDays(2));
        Show evening = createAnotherShow(data, inDays(3));
        Seat seat = data.seats().get(0);
        User a = createUser("a@test.com", Role.USER);
        User b = createUser("b@test.com", Role.USER);

        lockSeat(a, data.show(), seat, BookingStatus.PENDING);
        lockSeat(b, evening, seat, BookingStatus.PENDING);        // different show: fine

        assertThat(bookingSeatRepository.count()).isEqualTo(2);
    }
}
