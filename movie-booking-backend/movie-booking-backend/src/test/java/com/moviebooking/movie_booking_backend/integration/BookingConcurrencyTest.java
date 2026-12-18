package com.moviebooking.movie_booking_backend.integration;

import com.moviebooking.movie_booking_backend.entity.User;
import com.moviebooking.movie_booking_backend.entity.Role;
import com.moviebooking.movie_booking_backend.entity.*;
import com.moviebooking.movie_booking_backend.dto.*;
import com.moviebooking.movie_booking_backend.exception.ConflictException;
import com.moviebooking.movie_booking_backend.repository.*;

import com.moviebooking.movie_booking_backend.service.BookingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.*;

class BookingConcurrencyTest extends AbstractIntegrationTest {

    @Autowired
    BookingService bookingService;

    private List<User> createCustomers(int count) {
        return IntStream.range(0, count)
                .mapToObj(i -> createUser("customer" + i + "@test.com", Role.USER))
                .toList();
    }

    @Test
    void whenManyCustomersGrabTheSameSeatExactlyOneWins() throws Exception {
        TestShow data = createShow(2, 5, inDays(2));
        Long showId = data.show().getId();
        Long seatId = data.seats().get(0).getId();

        int customers = 8;
        List<User> users = createCustomers(customers);

        ExecutorService pool = Executors.newFixedThreadPool(customers);
        CountDownLatch ready = new CountDownLatch(customers);
        CountDownLatch go = new CountDownLatch(1);

        List<Future<Boolean>> results = new ArrayList<>();
        for (User user : users) {
            results.add(pool.submit(() -> {
                ready.countDown();
                go.await();                                  // everyone starts at the same instant
                try {
                    bookingService.createHold(user.getId(), holdRequest(showId, seatId));
                    return true;
                } catch (ConflictException | DataAccessException e) {
                    return false;                            // lost the race (or was a deadlock victim)
                }
            }));
        }

        ready.await();
        go.countDown();

        int winners = 0;
        for (Future<Boolean> result : results) {
            if (result.get(30, TimeUnit.SECONDS)) {
                winners++;
            }
        }
        pool.shutdown();

        assertThat(winners).isEqualTo(1);
        assertThat(bookingSeatRepository.findByShowIdAndSeatIdInAndActiveTrue(showId, List.of(seatId)))
                .hasSize(1);
    }

    @Test
    void customersWhoPickDifferentSeatsAllSucceed() throws Exception {
        TestShow data = createShow(2, 5, inDays(2));
        Long showId = data.show().getId();

        int customers = 8;
        List<User> users = createCustomers(customers);

        ExecutorService pool = Executors.newFixedThreadPool(customers);
        CountDownLatch go = new CountDownLatch(1);

        List<Future<BookingResponse>> results = new ArrayList<>();
        for (int i = 0; i < customers; i++) {
            User user = users.get(i);
            Long seatId = data.seats().get(i).getId();       // each customer gets their own seat
            results.add(pool.submit(() -> {
                go.await();
                return bookingService.createHold(user.getId(), holdRequest(showId, seatId));
            }));
        }

        go.countDown();
        for (Future<BookingResponse> result : results) {
            assertThat(result.get(30, TimeUnit.SECONDS).getStatus()).isEqualTo(BookingStatus.PENDING);
        }
        pool.shutdown();

        assertThat(bookingSeatRepository.count()).isEqualTo(customers);
    }
}
