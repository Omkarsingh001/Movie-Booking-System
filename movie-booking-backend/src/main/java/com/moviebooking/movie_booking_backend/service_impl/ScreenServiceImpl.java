package com.moviebooking.movie_booking_backend.service_impl;

import com.moviebooking.movie_booking_backend.dto.ScreenRequest;
import com.moviebooking.movie_booking_backend.dto.ScreenResponse;
import com.moviebooking.movie_booking_backend.entity.Cinema;
import com.moviebooking.movie_booking_backend.entity.Screen;
import com.moviebooking.movie_booking_backend.exception.ConflictException;
import com.moviebooking.movie_booking_backend.exception.ResourceNotFoundException;
import com.moviebooking.movie_booking_backend.repository.CinemaRepository;
import com.moviebooking.movie_booking_backend.repository.ScreenRepository;
import com.moviebooking.movie_booking_backend.repository.SeatRespository;
import com.moviebooking.movie_booking_backend.service.ScreenService;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ScreenServiceImpl implements ScreenService {

    private final ScreenRepository screenRepository;
    private final CinemaRepository cinemaRepository;
    private final SeatRespository seatRespository;

    @Override
    @Transactional
    public ScreenResponse createScreen(Long cinemaId, ScreenRequest request){
        Cinema cinema = cinemaRepository.findById(cinemaId)
                .orElseThrow(() -> new ResourceNotFoundException("Cinema not found with id:"+ cinemaId));

        if(screenRepository.existsByCinemaIdAndNameIgnoreCase(cinemaId,request.getName())){
            throw new ConflictException("This cinema already has a screen named "+ request.getName());
        }

        Screen screen = new Screen();
        screen.setName(request.getName());
        screen.setCinema(cinema);
        return mapToResponse(screenRepository.save(screen));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ScreenResponse> getScreensByCinema(Long cinemaId){
        if(!cinemaRepository.existsById(cinemaId)){
            throw new ResourceNotFoundException("Cinema not found with id:"+ cinemaId);
        }
        return screenRepository.findByCinemaId(cinemaId)
                .stream().map(this::mapToResponse).toList();
    }
    @Override
    @Transactional(readOnly = true)
    public ScreenResponse getScreenById(Long id){
        return mapToResponse(findScreenOrThrow(id));
    }

    @Override
    @Transactional
    public void deleteScreen(Long id){
        screenRepository.delete(findScreenOrThrow(id));
    }
    private Screen findScreenOrThrow(Long id){
        return screenRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Screen not found with id: "+id));
    }
    private ScreenResponse mapToResponse(Screen screen){
        return new ScreenResponse(
                screen.getId(),
                screen.getName(),
                screen.getCinema().getId(),
                screen.getCinema().getName(),
                seatRespository.countByScreenId(screen.getId())
        );
    }
}
