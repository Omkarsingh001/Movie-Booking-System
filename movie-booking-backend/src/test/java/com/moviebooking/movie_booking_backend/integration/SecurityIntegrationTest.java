package com.moviebooking.movie_booking_backend.integration;

import com.moviebooking.movie_booking_backend.entity.*;
import com.moviebooking.movie_booking_backend.dto.*;
import com.moviebooking.movie_booking_backend.service.BookingService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.*;

@AutoConfigureMockMvc
class SecurityIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    BookingService bookingService;

    private static final String MOVIE_JSON = """
            {"title":"New Movie","description":"A film","genre":"Drama","language":"English",
             "durationMinutes":120,"releaseDate":"2025-01-01","posterUrl":"/posters/x.jpg"}""";

    private User customer;
    private String customerAuth;
    private String adminAuth;

    @BeforeEach
    void setUp() {
        customer = createUser("customer@test.com", Role.USER);
        User admin = createUser("admin@test.com", Role.ADMIN);
        customerAuth = "Bearer " + jwtService.generateToken(customer);
        adminAuth = "Bearer " + jwtService.generateToken(admin);
    }

    // ---------- who may do what ----------

    @Test
    void publicPagesNeedNoLogin() throws Exception {
        mockMvc.perform(get("/api/movies")).andExpect(status().isOk());
        mockMvc.perform(get("/api/cinemas")).andExpect(status().isOk());
    }

    @Test
    void anonymousUsersCannotUseProtectedOrAdminEndpoints() throws Exception {
        mockMvc.perform(get("/api/admin/stats")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/bookings/my")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/movies").contentType(MediaType.APPLICATION_JSON).content(MOVIE_JSON))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void customersAreForbiddenFromEveryAdminEndpoint() throws Exception {
        mockMvc.perform(get("/api/admin/stats").header("Authorization", customerAuth))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/bookings").header("Authorization", customerAuth))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/payments").header("Authorization", customerAuth))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/movies").header("Authorization", customerAuth)
                        .contentType(MediaType.APPLICATION_JSON).content(MOVIE_JSON))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/movies/1").header("Authorization", customerAuth))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/cinemas").header("Authorization", customerAuth)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"X\",\"city\":\"Y\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/admin/shows").header("Authorization", customerAuth)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/screens/1/seats/generate").header("Authorization", customerAuth)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminsCanUseAdminEndpoints() throws Exception {
        mockMvc.perform(get("/api/admin/stats").header("Authorization", adminAuth))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/movies").header("Authorization", adminAuth)
                        .contentType(MediaType.APPLICATION_JSON).content(MOVIE_JSON))
                .andExpect(status().isCreated());
    }

    // ---------- login and registration ----------

    @Test
    void wrongPasswordAndUnknownEmailGiveTheSameGenericError() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"customer@test.com\",\"password\":\"WrongPass1\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Invalid email or password"));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@test.com\",\"password\":\"WrongPass1\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Invalid email or password"));
    }

    @Test
    void correctCredentialsReturnAToken() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"customer@test.com\",\"password\":\"Password@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("USER"));
    }

    @Test
    void invalidRegistrationReturnsFieldErrors() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"\",\"email\":\"nope\",\"password\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void registeringTwiceWithTheSameEmailIsRejected() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Dup\",\"email\":\"CUSTOMER@test.com\",\"password\":\"Password@123\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void aCustomerCanNeverRegisterAsAnAdmin() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"Sneaky\",\"email\":\"sneaky@test.com\","
                        + "\"password\":\"Password@123\",\"role\":\"ADMIN\"}"));

        // whatever the response was, no admin account may exist
        assertThat(userRepository.findByEmail("sneaky@test.com")
                .filter(user -> user.getRole() == Role.ADMIN)).isEmpty();
    }

    @Test
    void aTamperedTokenIsRejected() throws Exception {
        String token = jwtService.generateToken(customer);
        String tampered = token.substring(0, token.lastIndexOf('.') + 1) + "invalidsignature";

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + tampered))
                .andExpect(status().isUnauthorized());
    }

    // ---------- booking privacy and input checks ----------

    @Test
    void customersCannotSeeReleaseOrCancelSomeoneElsesBooking() throws Exception {
        User other = createUser("other@test.com", Role.USER);
        String otherAuth = "Bearer " + jwtService.generateToken(other);

        TestShow data = createShow(2, 5, inDays(3));
        BookingResponse booking = bookingService.createHold(
                customer.getId(), holdRequest(data.show().getId(), data.seats().get(0).getId()));
        String url = "/api/bookings/" + booking.getId();

        // the owner can see it
        mockMvc.perform(get(url).header("Authorization", customerAuth)).andExpect(status().isOk());

        // somebody else sees "not found", as if it did not exist
        mockMvc.perform(get(url).header("Authorization", otherAuth)).andExpect(status().isNotFound());
        mockMvc.perform(post(url + "/cancel").header("Authorization", otherAuth))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/bookings/holds/" + booking.getId()).header("Authorization", otherAuth))
                .andExpect(status().isNotFound());
    }

    @Test
    void holdRequestsWithBadDataAreRejected() throws Exception {
        TestShow data = createShow(2, 5, inDays(3));
        Long showId = data.show().getId();

        // no seats
        mockMvc.perform(post("/api/bookings/holds").header("Authorization", customerAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"showId\":" + showId + ",\"seatIds\":[]}"))
                .andExpect(status().isBadRequest());

        // too many seats
        mockMvc.perform(post("/api/bookings/holds").header("Authorization", customerAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"showId\":" + showId + ",\"seatIds\":[1,2,3,4,5,6,7]}"))
                .andExpect(status().isBadRequest());

        // an unknown show
        mockMvc.perform(post("/api/bookings/holds").header("Authorization", customerAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"showId\":999999,\"seatIds\":[1]}"))
                .andExpect(status().isNotFound());
    }
}
