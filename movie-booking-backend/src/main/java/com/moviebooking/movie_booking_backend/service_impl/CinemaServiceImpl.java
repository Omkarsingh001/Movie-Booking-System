package com.moviebooking.movie_booking_backend.service_impl;

import com.moviebooking.movie_booking_backend.dto.CinemaRequest;
import com.moviebooking.movie_booking_backend.dto.CinemaResponse;
import com.moviebooking.movie_booking_backend.entity.Cinema;
import com.moviebooking.movie_booking_backend.exception.ResourceNotFoundException;
import com.moviebooking.movie_booking_backend.repository.CinemaRepository;
import com.moviebooking.movie_booking_backend.service.CinemaService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;


@Service
@RequiredArgsConstructor
public class CinemaServiceImpl implements CinemaService {

    private final CinemaRepository cinemaRepository;
    @Override
    public CinemaResponse createCinema(CinemaRequest request) {
        Cinema cinema=new Cinema();
        cinema.setName(request.getName());
        cinema.setCity(request.getCity());
        cinema.setAddress(request.getAddress());
        return mapToResponse(cinemaRepository.save(cinema));

    }

    @Override
    public CinemaResponse getCinemaById(Long id) {
        return mapToResponse(findCinemaOrThrow(id));
    }

    @Override
    public List<CinemaResponse> getCinemas(String city) {
        List<Cinema> cinemas =(city == null || city.isBlank())
                ? cinemaRepository.findAll()
                : cinemaRepository.findByCityIgnoreCase(city);
        return cinemas.stream().map(this::mapToResponse).toList();
    }

    @Override
    public CinemaResponse updateCinema(Long id, CinemaRequest request) {
        Cinema cinema=findCinemaOrThrow(id);
        cinema.setName(request.getName());
        cinema.setCity(request.getCity());
        cinema.setAddress(request.getAddress());
        return mapToResponse(cinemaRepository.save(cinema));
    }

    @Override
    public void deleteCinema(Long id) {
        cinemaRepository.delete(findCinemaOrThrow(id));
    }

    private Cinema findCinemaOrThrow(Long id){
        return cinemaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cinema not found with id:" + id));
    }

    private CinemaResponse mapToResponse(Cinema cinema){
        return new CinemaResponse(
                cinema.getId(),
                cinema.getName(),
                cinema.getCity(),
                cinema.getAddress()
        );
    }
}
