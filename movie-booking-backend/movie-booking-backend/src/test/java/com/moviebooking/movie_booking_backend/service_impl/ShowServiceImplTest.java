package com.moviebooking.movie_booking_backend.service_impl;

import com.moviebooking.movie_booking_backend.dto.ShowRequest;
import com.moviebooking.movie_booking_backend.dto.ShowResponse;

import com.moviebooking.movie_booking_backend.entity.Cinema;
import com.moviebooking.movie_booking_backend.entity.Movie;
import com.moviebooking.movie_booking_backend.entity.Screen;
import com.moviebooking.movie_booking_backend.entity.Show;

import com.moviebooking.movie_booking_backend.exception.BadRequestException;
import com.moviebooking.movie_booking_backend.exception.ConflictException;
import com.moviebooking.movie_booking_backend.exception.ResourceNotFoundException;

import com.moviebooking.movie_booking_backend.repository.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

// AssertJ imports
import static org.assertj.core.api.Assertions.*;

// Mockito imports
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

@ExtendWith(MockitoExtension.class)
class ShowServiceImplTest {

    @Mock
    private ShowRepository showRepository;
    @Mock private MovieRepository movieRepository;
    @Mock private ScreenRepository screenRepository;
    @Mock private SeatRepository seatRepository;
    @Mock private BookingRepository bookingRepository;

    @InjectMocks
    private ShowServiceImpl showService;

    private Movie movie;
    private Screen screen;

    @BeforeEach
    void setUp() {
        movie = new Movie();
        movie.setId(1L);
        movie.setTitle("Inception");
        movie.setDurationMinutes(148);

        Cinema cinema = new Cinema();
        cinema.setId(1L);
        cinema.setName("PVR");
        cinema.setCity("Chandigarh");

        screen = new Screen();
        screen.setId(1L);
        screen.setName("Screen 1");
        screen.setCinema(cinema);
    }

    private ShowRequest request(LocalDateTime start) {
        ShowRequest request = new ShowRequest();
        request.setMovieId(1L);
        request.setScreenId(1L);
        request.setStartTime(start);
        request.setPrice(new BigDecimal("250.00"));
        return request;
    }

    @Test
    void endTimeIsMovieLengthPlusCleaningBuffer() {
        when(movieRepository.findById(1L)).thenReturn(Optional.of(movie));
        when(screenRepository.findById(1L)).thenReturn(Optional.of(screen));
        when(seatRepository.existsByScreenId(1L)).thenReturn(true);
        when(showRepository.existsByScreenIdAndStartTimeLessThanAndEndTimeGreaterThan(eq(1L), any(), any()))
                .thenReturn(false);
        when(showRepository.save(any(Show.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LocalDateTime start = LocalDateTime.of(2030, 1, 1, 18, 0);
        ShowResponse response = showService.createShow(request(start));

        // 148 minutes of film + 15 minutes of cleaning = 20:43
        assertThat(response.getEndTime()).isEqualTo(start.plusMinutes(163));
    }

    @Test
    void overlappingShowOnTheSameScreenIsRejected() {
        when(movieRepository.findById(1L)).thenReturn(Optional.of(movie));
        when(screenRepository.findById(1L)).thenReturn(Optional.of(screen));
        when(seatRepository.existsByScreenId(1L)).thenReturn(true);
        when(showRepository.existsByScreenIdAndStartTimeLessThanAndEndTimeGreaterThan(eq(1L), any(), any()))
                .thenReturn(true);

        assertThatThrownBy(() -> showService.createShow(request(LocalDateTime.of(2030, 1, 1, 18, 0))))
                .isInstanceOf(ConflictException.class);

        verify(showRepository, never()).save(any());
    }

    @Test
    void screenWithoutSeatsCannotHostAShow() {
        when(movieRepository.findById(1L)).thenReturn(Optional.of(movie));
        when(screenRepository.findById(1L)).thenReturn(Optional.of(screen));
        when(seatRepository.existsByScreenId(1L)).thenReturn(false);

        assertThatThrownBy(() -> showService.createShow(request(LocalDateTime.of(2030, 1, 1, 18, 0))))
                .isInstanceOf(BadRequestException.class);

        verify(showRepository, never()).save(any());
    }

    @Test
    void unknownMovieIsNotFound() {
        when(movieRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> showService.createShow(request(LocalDateTime.of(2030, 1, 1, 18, 0))))
                .isInstanceOf(ResourceNotFoundException.class);

        verifyNoInteractions(screenRepository);
    }

    @Test
    void showWithBookingsCannotBeDeleted() {
        Show show = new Show();
        show.setId(5L);
        when(showRepository.findById(5L)).thenReturn(Optional.of(show));
        when(bookingRepository.existsByShowId(5L)).thenReturn(true);

        assertThatThrownBy(() -> showService.deleteShow(5L)).isInstanceOf(ConflictException.class);

        verify(showRepository, never()).delete(any());
    }
}
