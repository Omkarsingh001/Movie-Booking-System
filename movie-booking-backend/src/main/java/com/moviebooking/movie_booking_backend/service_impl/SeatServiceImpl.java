package com.moviebooking.movie_booking_backend.service_impl;


import com.moviebooking.movie_booking_backend.dto.SeatLayoutRequest;
import com.moviebooking.movie_booking_backend.dto.SeatResponse;
import com.moviebooking.movie_booking_backend.dto.ShowSeatResponse;
import com.moviebooking.movie_booking_backend.entity.*;
import com.moviebooking.movie_booking_backend.exception.BadRequestException;
import com.moviebooking.movie_booking_backend.exception.ConflictException;
import com.moviebooking.movie_booking_backend.exception.ResourceNotFoundException;
import com.moviebooking.movie_booking_backend.repository.BookingSeatRepository;
import com.moviebooking.movie_booking_backend.repository.ScreenRepository;
import com.moviebooking.movie_booking_backend.repository.SeatRepository;
import com.moviebooking.movie_booking_backend.repository.ShowRepository;
import com.moviebooking.movie_booking_backend.service.PriceCalculator;
import com.moviebooking.movie_booking_backend.service.SeatService;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SeatServiceImpl implements SeatService {

    private final SeatRepository seatRepository;
    private final ScreenRepository screenRepository;
    private final ShowRepository showRepository;
    private final BookingSeatRepository bookingSeatRepository;
    private final  PriceCalculator priceCalculator;

    @Override
    @Transactional
    public List<SeatResponse> generateSeats(Long screenId, SeatLayoutRequest request){
        Screen screen = screenRepository.findById(screenId)
                .orElseThrow(() -> new ResourceNotFoundException("Screen not found with id:"+screenId));

        if(seatRepository.existsByScreenId(screenId)){
            throw new ConflictException("Seats already exist for this screen");
        }

        int premiumRows = request.getPremiumRows() == null ? 0 : request.getPremiumRows();
        if(premiumRows > request.getRows()){
            throw new BadRequestException("premiumRows cannot be more than rows");
        }

        List<Seat> seats = new ArrayList<>();
        for(int r =0 ; r<request.getRows();r++){
            String rowLabel = String.valueOf((char) ('A' + r));
            SeatType type = ( r >= request.getRows() - premiumRows)
                    ? SeatType.PREMIUM                    : SeatType.REGULAR;

            for(int n =1 ; n <= request.getSeatsPerRow();n++){
                Seat seat = new Seat();
                seat.setRowLabel(rowLabel);
                seat.setSeatNumber(n);
                seat.setSeatType(type);
                seat.setScreen(screen);
                seats.add(seat);
            }
        }
        return seatRepository.saveAll(seats).stream().map(this::mapToResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShowSeatResponse> getSeatsForShow(Long showId) {
        Show show = showRepository.findById(showId)
                .orElseThrow(() -> new ResourceNotFoundException("Show not found with id: " + showId));

        LocalDateTime now = LocalDateTime.now();


        Map<Long, SeatStatus> statusBySeat = new HashMap<>();
        for (BookingSeat bs : bookingSeatRepository.findActiveByShowId(showId)) {
            Booking booking = bs.getBooking();
            if (booking.getStatus() == BookingStatus.CONFIRMED) {
                statusBySeat.put(bs.getSeat().getId(), SeatStatus.BOOKED);
            } else if (booking.getStatus() == BookingStatus.PENDING
                    && booking.getHoldExpiresAt().isAfter(now)) {
                statusBySeat.put(bs.getSeat().getId(), SeatStatus.HELD);
            }

        }

        return seatRepository.findByScreenIdOrderByRowLabelAscSeatNumberAsc(show.getScreen().getId())
                .stream()
                .map(seat -> new ShowSeatResponse(
                        seat.getId(),
                        seat.getRowLabel(),
                        seat.getSeatNumber(),
                        seat.getSeatType(),
                        statusBySeat.getOrDefault(seat.getId(), SeatStatus.AVAILABLE),
                        priceCalculator.seatPrice(show.getPrice(), seat.getSeatType())))
                .toList();
    }
    @Override
    @Transactional(readOnly = true)
    public List<SeatResponse> getSeatsByScreen(Long screenId){
        if(!screenRepository.existsById(screenId)){
            throw new ResourceNotFoundException("Screen not found with id: "+ screenId);
        }
        return seatRepository.findByScreenIdOrderByRowLabelAscSeatNumberAsc(screenId)
                .stream().map(this::mapToResponse).toList();
    }
    private SeatResponse mapToResponse(Seat seat){
        return new SeatResponse(seat.getId(),seat.getRowLabel(),seat.getSeatNumber(),seat.getSeatType());
    }


}