package com.moviebooking.movie_booking_backend.integration;

import com.moviebooking.movie_booking_backend.dto.*;
import com.moviebooking.movie_booking_backend.entity.*;
import com.moviebooking.movie_booking_backend.exception.BadRequestException;
import com.moviebooking.movie_booking_backend.exception.*;
import com.moviebooking.movie_booking_backend.payment.RazorpayClient;
//import com.moviebooking.movie_booking_backend.payment.SignatureVerifier;
import com.moviebooking.movie_booking_backend.repository.*;
//import com.moviebooking.movie_booking_backend.security.JwtService;
import com.moviebooking.movie_booking_backend.service.*;
import com.moviebooking.movie_booking_backend.service_impl.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class PaymentFlowIntegrationTest extends AbstractIntegrationTest {

    @MockitoBean
    RazorpayClient razorpayClient;

    @Autowired
    BookingService bookingService;
    @Autowired
    PaymentService paymentService;
    @Autowired
    SeatService seatService;

    @Value("${razorpay.key-secret}") String keySecret;
    @Value("${razorpay.webhook-secret}") String webhookSecret;

    private User customer;
    private TestShow data;
    private BookingResponse booking;
    private OrderResponse order;

    @BeforeEach
    void setUp() {
        customer = createUser("customer@test.com", Role.USER);
        data = createShow(2, 5, inDays(3));
        booking = bookingService.createHold(
                customer.getId(), holdRequest(data.show().getId(), data.seats().get(0).getId()));

        when(razorpayClient.getKeyId()).thenReturn("rzp_test_unit");
        when(razorpayClient.createOrder(anyLong(), anyString(), anyMap()))
                .thenReturn(Map.<String, Object>of("id", "order_TEST1"));

        CreateOrderRequest request = new CreateOrderRequest();
        request.setBookingId(booking.getId());
        order = paymentService.createOrder(customer.getId(), request);
    }

    // ---------- helpers ----------

    private Map<String, Object> razorpayPayment(String status) {
        return Map.<String, Object>of("order_id", "order_TEST1", "amount", order.getAmount(), "status", status);
    }

    private VerifyPaymentRequest verifyRequest(String signature) {
        VerifyPaymentRequest request = new VerifyPaymentRequest();
        request.setRazorpayOrderId("order_TEST1");
        request.setRazorpayPaymentId("pay_TEST1");
        request.setRazorpaySignature(signature);
        return request;
    }

    private VerifyPaymentRequest validVerifyRequest() throws Exception {
        return verifyRequest(hmacHex("order_TEST1|pay_TEST1", keySecret));
    }

    private byte[] webhookBody(String event, String paymentId) {
        String json = "{\"event\":\"" + event + "\",\"payload\":{\"payment\":{\"entity\":"
                + "{\"id\":\"" + paymentId + "\",\"order_id\":\"order_TEST1\",\"amount\":"
                + order.getAmount() + "}}}}";
        return json.getBytes(StandardCharsets.UTF_8);
    }

    private String sign(byte[] body) throws Exception {
        return hmacHex(new String(body, StandardCharsets.UTF_8), webhookSecret);
    }

    private BookingStatus bookingStatus() {
        return bookingRepository.findById(booking.getId()).orElseThrow().getStatus();
    }

    private Payment payment() {
        return paymentRepository.findByRazorpayOrderId("order_TEST1").orElseThrow();
    }

    private SeatStatus seatStatus() {
        Long seatId = data.seats().get(0).getId();
        return seatService.getSeatsForShow(data.show().getId()).stream()
                .filter(seat -> seat.getSeatId().equals(seatId))
                .findFirst().orElseThrow().getStatus();
    }

    // ---------- tests ----------

    @Test
    void orderAmountIsTheServerCalculatedPriceInPaise() {
        // one regular seat at a base price of 200.00 rupees
        assertThat(order.getAmount()).isEqualTo(20000L);
        assertThat(order.getOrderId()).isEqualTo("order_TEST1");
    }

    @Test
    void aSuccessfulPaymentConfirmsTheBookingAndMarksTheSeatBooked() throws Exception {
        when(razorpayClient.fetchPayment("pay_TEST1")).thenReturn(razorpayPayment("captured"));

        PaymentResultResponse result = paymentService.verifyPayment(customer.getId(), validVerifyRequest());

        assertThat(result.getBookingStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(bookingStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(payment().getStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(seatStatus()).isEqualTo(SeatStatus.BOOKED);
    }

    @Test
    void verifyingTheSamePaymentTwiceChangesNothing() throws Exception {
        when(razorpayClient.fetchPayment("pay_TEST1")).thenReturn(razorpayPayment("captured"));

        paymentService.verifyPayment(customer.getId(), validVerifyRequest());
        LocalDateTime paidAt = payment().getPaidAt();
        PaymentResultResponse second = paymentService.verifyPayment(customer.getId(), validVerifyRequest());

        assertThat(second.getBookingStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(payment().getPaidAt()).isEqualTo(paidAt);
        verify(razorpayClient, never()).refundPayment(any(), anyLong(), anyMap());
    }

    @Test
    void aForgedSignatureIsRejectedAndTheBookingStaysPending() {
        assertThatThrownBy(() -> paymentService.verifyPayment(customer.getId(), verifyRequest("forged")))
                .isInstanceOf(BadRequestException.class);

        verify(razorpayClient, never()).fetchPayment(anyString());
        assertThat(bookingStatus()).isEqualTo(BookingStatus.PENDING);
        assertThat(seatStatus()).isEqualTo(SeatStatus.HELD);
    }

    @Test
    void aFailedPaymentDoesNotConfirmTheBooking() throws Exception {
        when(razorpayClient.fetchPayment("pay_TEST1")).thenReturn(razorpayPayment("failed"));

        assertThatThrownBy(() -> paymentService.verifyPayment(customer.getId(), validVerifyRequest()))
                .isInstanceOf(ConflictException.class);

        assertThat(bookingStatus()).isEqualTo(BookingStatus.PENDING);
        assertThat(payment().getStatus()).isEqualTo(PaymentStatus.CREATED);
        assertThat(seatStatus()).isEqualTo(SeatStatus.HELD);
    }

    @Test
    void duplicateWebhooksConfirmTheBookingOnlyOnce() throws Exception {
        byte[] body = webhookBody("payment.captured", "pay_TEST1");

        paymentService.handleWebhook(body, sign(body));
        LocalDateTime paidAt = payment().getPaidAt();
        paymentService.handleWebhook(body, sign(body));

        assertThat(bookingStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(payment().getStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(payment().getPaidAt()).isEqualTo(paidAt);
        verify(razorpayClient, never()).refundPayment(any(), anyLong(), anyMap());
    }

    @Test
    void aWebhookWithAnInvalidSignatureChangesNothing() {
        byte[] body = webhookBody("payment.captured", "pay_TEST1");

        assertThatThrownBy(() -> paymentService.handleWebhook(body, "not-a-real-signature"))
                .isInstanceOf(BadRequestException.class);

        assertThat(bookingStatus()).isEqualTo(BookingStatus.PENDING);
    }

    @Test
    void cancellingRefundsThePaymentAndFreesTheSeat() throws Exception {
        when(razorpayClient.fetchPayment("pay_TEST1")).thenReturn(razorpayPayment("captured"));
        when(razorpayClient.refundPayment(eq("pay_TEST1"), eq(order.getAmount()), anyMap()))
                .thenReturn(Map.<String, Object>of("id", "rfnd_1", "status", "processed"));
        paymentService.verifyPayment(customer.getId(), validVerifyRequest());

        BookingResponse cancelled = bookingService.cancelBooking(booking.getId(), customer.getId());

        assertThat(cancelled.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(payment().getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(payment().getRazorpayRefundId()).isEqualTo("rfnd_1");
        assertThat(seatStatus()).isEqualTo(SeatStatus.AVAILABLE);

        // a second cancel must not refund again
        assertThatThrownBy(() -> bookingService.cancelBooking(booking.getId(), customer.getId()))
                .isInstanceOf(ConflictException.class);
        verify(razorpayClient, times(1)).refundPayment(any(), anyLong(), anyMap());
    }

    @Test
    void paymentArrivingAfterTheHoldExpiredIsRefundedNotConfirmed() throws Exception {
        forceHoldExpiry(booking.getId());
        assertThat(bookingService.expireStaleHolds()).isEqualTo(1);

        when(razorpayClient.refundPayment(eq("pay_LATE"), eq(order.getAmount()), anyMap()))
                .thenReturn(Map.<String, Object>of("id", "rfnd_late"));
        byte[] body = webhookBody("payment.captured", "pay_LATE");

        paymentService.handleWebhook(body, sign(body));

        assertThat(bookingStatus()).isEqualTo(BookingStatus.EXPIRED);
        assertThat(payment().getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        verify(razorpayClient).refundPayment(eq("pay_LATE"), eq(order.getAmount()), anyMap());
    }
}