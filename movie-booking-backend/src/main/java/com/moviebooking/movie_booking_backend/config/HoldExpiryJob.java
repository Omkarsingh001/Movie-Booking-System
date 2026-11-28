package com.moviebooking.movie_booking_backend.config;


import com.moviebooking.movie_booking_backend.service.BookingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "app.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class HoldExpiryJob {

    private final BookingService bookingService;

    @Scheduled(fixedRate = 60_000)
    public void releaseExpireHolds(){
        int released = bookingService.expireStaleHolds();
        if(released > 0){
            log.info("Released {} expired seat holds(s)", released);
        }
    }
}
