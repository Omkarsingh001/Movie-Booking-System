package com.moviebooking.movie_booking_backend.integration;

import com.moviebooking.movie_booking_backend.dto.HoldRequest;
import com.moviebooking.movie_booking_backend.entity.*;
import com.moviebooking.movie_booking_backend.repository.*;
import com.moviebooking.movie_booking_backend.security.JwtService;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
@SpringBootTest
@ActiveProfiles("test")
abstract class AbstractIntegrationTest {

    @Autowired UserRepository userRepository;
    @Autowired MovieRepository movieRepository;
    @Autowired CinemaRepository cinemaRepository;
    @Autowired ScreenRepository screenRepository;
    @Autowired SeatRepository seatRepository;
    @Autowired ShowRepository showRepository;
    @Autowired BookingRepository bookingRepository;
    @Autowired BookingSeatRepository bookingSeatRepository;
    @Autowired PaymentRepository paymentRepository;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired JwtService jwtService;

    @Value("${spring.datasource.url}")
    private String datasourceUrl;

    record TestShow(Show show, List<Seat> seats) {}

    @BeforeEach
    void cleanDatabase() {
        // safety net: never wipe anything except the dedicated test database
        assertThat(datasourceUrl).contains("movie_booking_test");

        paymentRepository.deleteAllInBatch();
        bookingSeatRepository.deleteAllInBatch();
        bookingRepository.deleteAllInBatch();
        showRepository.deleteAllInBatch();
        seatRepository.deleteAllInBatch();
        screenRepository.deleteAllInBatch();
        cinemaRepository.deleteAllInBatch();
        movieRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
    }

    // ---------- test data helpers ----------

    static LocalDateTime inDays(int days) {
        return LocalDateTime.now().plusDays(days);
    }

    User createUser(String email, Role role) {
        User user = new User();
        user.setFullName("Test " + role);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode("Password@123"));
        user.setRole(role);
        return userRepository.save(user);
    }

    // a movie, cinema, screen with rows x seatsPerRow seats (last row premium) and one show
    TestShow createShow(int rows, int seatsPerRow, LocalDateTime start) {
        Movie movie = new Movie();
        movie.setTitle("Test Movie");
        movie.setGenre("Drama");
        movie.setLanguage("English");
        movie.setDurationMinutes(120);
        movie = movieRepository.save(movie);

        Cinema cinema = new Cinema();
        cinema.setName("Test Cinema");
        cinema.setCity("Chandigarh");
        cinema = cinemaRepository.save(cinema);

        Screen screen = new Screen();
        screen.setName("Screen 1");
        screen.setCinema(cinema);
        screen = screenRepository.save(screen);

        List<Seat> seats = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            for (int n = 1; n <= seatsPerRow; n++) {
                Seat seat = new Seat();
                seat.setRowLabel(String.valueOf((char) ('A' + r)));
                seat.setSeatNumber(n);
                seat.setSeatType(r == rows - 1 ? SeatType.PREMIUM : SeatType.REGULAR);
                seat.setScreen(screen);
                seats.add(seat);
            }
        }
        seats = seatRepository.saveAll(seats);

        Show show = newShow(movie, screen, start);
        return new TestShow(show, seats);
    }

    // a second show on the same screen as an existing one
    Show createAnotherShow(TestShow data, LocalDateTime start) {
        return newShow(data.show().getMovie(), data.show().getScreen(), start);
    }

    private Show newShow(Movie movie, Screen screen, LocalDateTime start) {
        Show show = new Show();
        show.setMovie(movie);
        show.setScreen(screen);
        show.setStartTime(start);
        show.setEndTime(start.plusMinutes(135));
        show.setPrice(new BigDecimal("200.00"));
        return showRepository.save(show);
    }

    HoldRequest holdRequest(Long showId, Long... seatIds) {
        HoldRequest request = new HoldRequest();
        request.setShowId(showId);
        request.setSeatIds(List.of(seatIds));
        return request;
    }

    // writes a booking with one locked seat straight to the database
    Booking lockSeat(User user, Show show, Seat seat, BookingStatus status) {
        Booking booking = new Booking();
        booking.setReference("CB" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        booking.setUser(user);
        booking.setShow(show);
        booking.setStatus(status);
        booking.setTotalAmount(new BigDecimal("200.00"));
        booking.setHoldExpiresAt(LocalDateTime.now().plusMinutes(5));

        BookingSeat bookingSeat = new BookingSeat();
        bookingSeat.setBooking(booking);
        bookingSeat.setShow(show);
        bookingSeat.setSeat(seat);
        bookingSeat.setPrice(new BigDecimal("200.00"));
        booking.getSeats().add(bookingSeat);

        return bookingRepository.saveAndFlush(booking);
    }

    // pretend the hold ran out without waiting five minutes
    void forceHoldExpiry(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId).orElseThrow();
        booking.setHoldExpiresAt(LocalDateTime.now().minusMinutes(1));
        bookingRepository.saveAndFlush(booking);
    }

    static String hmacHex(String data, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }
}
