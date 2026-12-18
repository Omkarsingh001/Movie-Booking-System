package com.moviebooking.movie_booking_backend.config;

import com.moviebooking.movie_booking_backend.entity.*;
import com.moviebooking.movie_booking_backend.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
@Profile("demo")
@RequiredArgsConstructor
@Slf4j
public class DemoDataSeeder implements CommandLineRunner {

    private static final int[][] SLOTS = {{11, 0}, {14, 30}, {18, 0}, {21, 30}};

    private final MovieRepository movieRepository;
    private final CinemaRepository cinemaRepository;
    private final ScreenRepository screenRepository;
    private final SeatRepository seatRepository;
    private final ShowRepository showRepository;

    @Override
    @Transactional
    public void run(String... args) {
        if (movieRepository.count() == 0) {
            createCatalogue();
        }
        // a restarted demo always has upcoming shows to click on
        if (showRepository.countByStartTimeAfter(LocalDateTime.now()) == 0) {
            createShows();
        }
    }

    private void createCatalogue() {
        saveMovie("Inception", "A thief who steals secrets through dreams.", "Sci-Fi", 148, "2010-07-16", "inception");
        saveMovie("Interstellar", "Explorers travel through a wormhole to save humanity.", "Sci-Fi", 169, "2014-11-07", "interstellar");
        saveMovie("Shutter Island", "A marshal investigates a disappearance at a hospital for the criminally insane.", "Mystery Thriller", 138, "2010-02-19", "shutter-island");
        saveMovie("The Matrix", "A hacker discovers the truth about his reality.", "Sci-Fi", 136, "1999-03-31", "the-matrix");
        saveMovie("Tenet", "A secret agent manipulates the flow of time.", "Sci-Fi", 150, "2020-09-03", "tenet");
        saveMovie("The Prestige", "Two rival magicians push a feud to its limits.", "Mystery Thriller", 130, "2006-10-20", "the-prestige");

        createCinemaWithScreens("PVR Elante", "Chandigarh", "Industrial Area Phase 1");
        createCinemaWithScreens("INOX Mohali", "Mohali", "Phase 8, Industrial Area");
        log.info("Demo catalogue created");
    }

    private void saveMovie(String title, String description, String genre,
                           int minutes, String releaseDate, String posterSlug) {
        Movie movie = new Movie();
        movie.setTitle(title);
        movie.setDescription(description);
        movie.setGenre(genre);
        movie.setLanguage("English");
        movie.setDurationMinutes(minutes);
        movie.setReleaseDate(LocalDate.parse(releaseDate));
        movie.setPosterUrl("/posters/" + posterSlug + ".jpg");
        movieRepository.save(movie);
    }

    private void createCinemaWithScreens(String name, String city, String address) {
        Cinema cinema = new Cinema();
        cinema.setName(name);
        cinema.setCity(city);
        cinema.setAddress(address);
        cinema = cinemaRepository.save(cinema);

        for (int number = 1; number <= 2; number++) {
            Screen screen = new Screen();
            screen.setName("Screen " + number);
            screen.setCinema(cinema);
            screen = screenRepository.save(screen);
            createSeats(screen, 8, 12, 2);
        }
    }

    private void createSeats(Screen screen, int rows, int seatsPerRow, int premiumRows) {
        List<Seat> seats = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            for (int n = 1; n <= seatsPerRow; n++) {
                Seat seat = new Seat();
                seat.setRowLabel(String.valueOf((char) ('A' + r)));
                seat.setSeatNumber(n);
                seat.setSeatType(r >= rows - premiumRows ? SeatType.PREMIUM : SeatType.REGULAR);
                seat.setScreen(screen);
                seats.add(seat);
            }
        }
        seatRepository.saveAll(seats);
    }

    private void createShows() {
        List<Movie> movies = movieRepository.findAll();
        List<Screen> screens = screenRepository.findAll();
        if (movies.isEmpty() || screens.isEmpty()) {
            return;
        }

        LocalDate tomorrow = LocalDate.now().plusDays(1);
        int next = 0;

        for (int day = 0; day < 5; day++) {
            for (Screen screen : screens) {
                for (int[] slot : SLOTS) {
                    Movie movie = movies.get(next++ % movies.size());
                    LocalDateTime start = tomorrow.plusDays(day).atTime(slot[0], slot[1]);

                    Show show = new Show();
                    show.setMovie(movie);
                    show.setScreen(screen);
                    show.setStartTime(start);
                    show.setEndTime(start.plusMinutes(movie.getDurationMinutes() + 15));
                    show.setPrice(new BigDecimal(slot[0] >= 18 ? "250.00" : "200.00"));
                    showRepository.save(show);
                }
            }
        }
        log.info("Demo shows created for the next 5 days");
    }
}
