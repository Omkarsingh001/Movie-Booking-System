package com.moviebooking.movie_booking_backend.service_impl;

import com.moviebooking.movie_booking_backend.dto.CreateOrderRequest;
import com.moviebooking.movie_booking_backend.dto.OrderResponse;
import com.moviebooking.movie_booking_backend.dto.VerifyPaymentRequest;
import com.moviebooking.movie_booking_backend.dto.PaymentResultResponse;

import com.moviebooking.movie_booking_backend.entity.*;

import com.moviebooking.movie_booking_backend.exception.BadRequestException;
import com.moviebooking.movie_booking_backend.exception.ConflictException;
import com.moviebooking.movie_booking_backend.exception.ResourceNotFoundException;

import com.moviebooking.movie_booking_backend.payment.RazorpayClient;
import com.moviebooking.movie_booking_backend.payment.SignatureVerifier;
import com.moviebooking.movie_booking_backend.repository.BookingRepository;
import com.moviebooking.movie_booking_backend.repository.PaymentRepository;
import com.moviebooking.movie_booking_backend.service_impl.PaymentServiceImpl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    @Mock private PaymentRepository paymentRepository;
    @Mock
    private BookingRepository bookingRepository;
    @Mock private RazorpayClient razorpayClient;
    @Mock private SignatureVerifier signatureVerifier;

    @InjectMocks private PaymentServiceImpl paymentService;

    private static final long USER_ID = 1L;

    private Booking booking(BookingStatus status) {
        User user = new User();
        user.setId(USER_ID);

        Booking booking = new Booking();
        booking.setId(10L);
        booking.setReference("CBTEST0001");
        booking.setUser(user);
        booking.setStatus(status);
        booking.setTotalAmount(new BigDecimal("250.00"));
        booking.setHoldExpiresAt(LocalDateTime.now().plusMinutes(5));
        return booking;
    }

    private Payment payment(Booking booking, PaymentStatus status) {
        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setRazorpayOrderId("order_1");
        payment.setAmount(new BigDecimal("250.00"));
        payment.setStatus(status);
        return payment;
    }

    private VerifyPaymentRequest verifyRequest() {
        VerifyPaymentRequest request = new VerifyPaymentRequest();
        request.setRazorpayOrderId("order_1");
        request.setRazorpayPaymentId("pay_1");
        request.setRazorpaySignature("sig");
        return request;
    }

    private Map<String, Object> razorpayPayment(long paise, String status) {
        return Map.<String, Object>of("order_id", "order_1", "amount", paise, "status", status);
    }

    private byte[] webhookBody(String event, long paise) {
        String json = "{\"event\":\"" + event + "\",\"payload\":{\"payment\":{\"entity\":"
                + "{\"id\":\"pay_1\",\"order_id\":\"order_1\",\"amount\":" + paise + "}}}}";
        return json.getBytes(StandardCharsets.UTF_8);
    }

    // ---------- creating the order ----------

    @Test
    void orderAmountComesFromTheDatabaseInPaise() {
        Booking booking = booking(BookingStatus.PENDING);
        when(bookingRepository.findByIdAndUserId(10L, USER_ID)).thenReturn(Optional.of(booking));
        when(razorpayClient.createOrder(eq(25000L), eq("CBTEST0001"), anyMap()))
                .thenReturn(Map.<String, Object>of("id", "order_NEW"));

        CreateOrderRequest request = new CreateOrderRequest();
        request.setBookingId(10L);
        OrderResponse response = paymentService.createOrder(USER_ID, request);

        assertThat(response.getOrderId()).isEqualTo("order_NEW");
        assertThat(response.getAmount()).isEqualTo(25000L);     // 250.00 rupees = 25000 paise
        // the first payment attempt gives the customer a fair window to pay
        assertThat(booking.getHoldExpiresAt()).isAfter(LocalDateTime.now().plusMinutes(9));
    }

    @Test
    void anOpenOrderIsReusedInsteadOfCreatingAnother() {
        Booking booking = booking(BookingStatus.PENDING);
        when(bookingRepository.findByIdAndUserId(10L, USER_ID)).thenReturn(Optional.of(booking));
        when(paymentRepository.findFirstByBookingIdAndStatusOrderByIdDesc(10L, PaymentStatus.CREATED))
                .thenReturn(Optional.of(payment(booking, PaymentStatus.CREATED)));

        CreateOrderRequest request = new CreateOrderRequest();
        request.setBookingId(10L);
        OrderResponse response = paymentService.createOrder(USER_ID, request);

        assertThat(response.getOrderId()).isEqualTo("order_1");
        verify(razorpayClient, never()).createOrder(anyLong(), anyString(), anyMap());
    }

    @Test
    void noOrderForABookingWhoseHoldHasExpired() {
        Booking booking = booking(BookingStatus.PENDING);
        booking.setHoldExpiresAt(LocalDateTime.now().minusMinutes(1));
        when(bookingRepository.findByIdAndUserId(10L, USER_ID)).thenReturn(Optional.of(booking));

        CreateOrderRequest request = new CreateOrderRequest();
        request.setBookingId(10L);

        assertThatThrownBy(() -> paymentService.createOrder(USER_ID, request))
                .isInstanceOf(ConflictException.class);

        verifyNoInteractions(razorpayClient);
    }

    // ---------- verifying after the popup ----------

    @Test
    void forgedSignatureIsRejectedBeforeAskingRazorpay() {
        Payment payment = payment(booking(BookingStatus.PENDING), PaymentStatus.CREATED);
        when(paymentRepository.findByRazorpayOrderId("order_1")).thenReturn(Optional.of(payment));
        when(signatureVerifier.isValidPaymentSignature("order_1", "pay_1", "sig")).thenReturn(false);

        assertThatThrownBy(() -> paymentService.verifyPayment(USER_ID, verifyRequest()))
                .isInstanceOf(BadRequestException.class);

        verifyNoInteractions(razorpayClient);
        assertThat(payment.getBooking().getStatus()).isEqualTo(BookingStatus.PENDING);
    }

    @Test
    void anotherUsersOrderIsNotFound() {
        Payment payment = payment(booking(BookingStatus.PENDING), PaymentStatus.CREATED);
        when(paymentRepository.findByRazorpayOrderId("order_1")).thenReturn(Optional.of(payment));

        assertThatThrownBy(() -> paymentService.verifyPayment(99L, verifyRequest()))
                .isInstanceOf(ResourceNotFoundException.class);

        verifyNoInteractions(signatureVerifier, razorpayClient);
    }

    @Test
    void paidAmountThatDoesNotMatchTheOrderIsRejected() {
        Payment payment = payment(booking(BookingStatus.PENDING), PaymentStatus.CREATED);
        when(paymentRepository.findByRazorpayOrderId("order_1")).thenReturn(Optional.of(payment));
        when(signatureVerifier.isValidPaymentSignature("order_1", "pay_1", "sig")).thenReturn(true);
        when(razorpayClient.fetchPayment("pay_1")).thenReturn(razorpayPayment(100, "captured"));

        assertThatThrownBy(() -> paymentService.verifyPayment(USER_ID, verifyRequest()))
                .isInstanceOf(BadRequestException.class);

        assertThat(payment.getBooking().getStatus()).isEqualTo(BookingStatus.PENDING);
    }

    @Test
    void aPaymentThatIsNotCapturedNeverConfirmsTheBooking() {
        Payment payment = payment(booking(BookingStatus.PENDING), PaymentStatus.CREATED);
        when(paymentRepository.findByRazorpayOrderId("order_1")).thenReturn(Optional.of(payment));
        when(signatureVerifier.isValidPaymentSignature("order_1", "pay_1", "sig")).thenReturn(true);
        when(razorpayClient.fetchPayment("pay_1")).thenReturn(razorpayPayment(25000, "failed"));

        assertThatThrownBy(() -> paymentService.verifyPayment(USER_ID, verifyRequest()))
                .isInstanceOf(ConflictException.class);

        assertThat(payment.getBooking().getStatus()).isEqualTo(BookingStatus.PENDING);
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.CREATED);
    }

    @Test
    void aVerifiedCapturedPaymentConfirmsTheBooking() {
        Payment payment = payment(booking(BookingStatus.PENDING), PaymentStatus.CREATED);
        when(paymentRepository.findByRazorpayOrderId("order_1")).thenReturn(Optional.of(payment));
        when(signatureVerifier.isValidPaymentSignature("order_1", "pay_1", "sig")).thenReturn(true);
        when(razorpayClient.fetchPayment("pay_1")).thenReturn(razorpayPayment(25000, "captured"));

        PaymentResultResponse result = paymentService.verifyPayment(USER_ID, verifyRequest());

        assertThat(result.getBookingStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(payment.getRazorpayPaymentId()).isEqualTo("pay_1");
    }

    @Test
    void anAuthorizedPaymentIsCapturedBeforeConfirming() {
        Payment payment = payment(booking(BookingStatus.PENDING), PaymentStatus.CREATED);
        when(paymentRepository.findByRazorpayOrderId("order_1")).thenReturn(Optional.of(payment));
        when(signatureVerifier.isValidPaymentSignature("order_1", "pay_1", "sig")).thenReturn(true);
        when(razorpayClient.fetchPayment("pay_1")).thenReturn(razorpayPayment(25000, "authorized"));
        when(razorpayClient.capturePayment("pay_1", 25000L)).thenReturn(razorpayPayment(25000, "captured"));

        PaymentResultResponse result = paymentService.verifyPayment(USER_ID, verifyRequest());

        assertThat(result.getBookingStatus()).isEqualTo(BookingStatus.CONFIRMED);
        verify(razorpayClient).capturePayment("pay_1", 25000L);
    }

    @Test
    void verifyingTheSamePaymentTwiceIsHarmless() {
        Payment payment = payment(booking(BookingStatus.PENDING), PaymentStatus.CREATED);
        when(paymentRepository.findByRazorpayOrderId("order_1")).thenReturn(Optional.of(payment));
        when(signatureVerifier.isValidPaymentSignature("order_1", "pay_1", "sig")).thenReturn(true);
        when(razorpayClient.fetchPayment("pay_1")).thenReturn(razorpayPayment(25000, "captured"));

        paymentService.verifyPayment(USER_ID, verifyRequest());
        PaymentResultResponse second = paymentService.verifyPayment(USER_ID, verifyRequest());

        assertThat(second.getBookingStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(second.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
        verify(razorpayClient, never()).refundPayment(any(), anyLong(), anyMap());
    }

    @Test
    void moneyThatArrivesForAnExpiredBookingIsRefundedNotConfirmed() {
        Payment payment = payment(booking(BookingStatus.EXPIRED), PaymentStatus.CREATED);
        when(paymentRepository.findByRazorpayOrderId("order_1")).thenReturn(Optional.of(payment));
        when(signatureVerifier.isValidPaymentSignature("order_1", "pay_1", "sig")).thenReturn(true);
        when(razorpayClient.fetchPayment("pay_1")).thenReturn(razorpayPayment(25000, "captured"));
        when(razorpayClient.refundPayment(eq("pay_1"), eq(25000L), anyMap()))
                .thenReturn(Map.<String, Object>of("id", "rfnd_1"));

        PaymentResultResponse result = paymentService.verifyPayment(USER_ID, verifyRequest());

        assertThat(result.getBookingStatus()).isEqualTo(BookingStatus.EXPIRED);
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(payment.getRazorpayRefundId()).isEqualTo("rfnd_1");
    }

    // ---------- webhooks ----------

    @Test
    void webhookWithABadSignatureIsRejectedAndTouchesNothing() {
        when(signatureVerifier.isValidWebhookSignature(any(byte[].class), eq("bad"))).thenReturn(false);

        assertThatThrownBy(() -> paymentService.handleWebhook(webhookBody("payment.captured", 25000), "bad"))
                .isInstanceOf(BadRequestException.class);

        verifyNoInteractions(paymentRepository);
    }

    @Test
    void duplicateCapturedWebhooksConfirmOnlyOnce() {
        Payment payment = payment(booking(BookingStatus.PENDING), PaymentStatus.CREATED);
        when(signatureVerifier.isValidWebhookSignature(any(byte[].class), eq("good"))).thenReturn(true);
        when(paymentRepository.findByRazorpayOrderId("order_1")).thenReturn(Optional.of(payment));

        paymentService.handleWebhook(webhookBody("payment.captured", 25000), "good");
        LocalDateTime firstPaidAt = payment.getPaidAt();
        paymentService.handleWebhook(webhookBody("payment.captured", 25000), "good");

        assertThat(payment.getBooking().getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(payment.getPaidAt()).isEqualTo(firstPaidAt);
        verify(razorpayClient, never()).refundPayment(any(), anyLong(), anyMap());
    }

    @Test
    void webhookWithTheWrongAmountIsIgnored() {
        Payment payment = payment(booking(BookingStatus.PENDING), PaymentStatus.CREATED);
        when(signatureVerifier.isValidWebhookSignature(any(byte[].class), eq("good"))).thenReturn(true);
        when(paymentRepository.findByRazorpayOrderId("order_1")).thenReturn(Optional.of(payment));

        paymentService.handleWebhook(webhookBody("payment.captured", 100), "good");

        assertThat(payment.getBooking().getStatus()).isEqualTo(BookingStatus.PENDING);
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.CREATED);
    }

    @Test
    void failedPaymentWebhookMarksThePaymentButNotTheBooking() {
        Payment payment = payment(booking(BookingStatus.PENDING), PaymentStatus.CREATED);
        when(signatureVerifier.isValidWebhookSignature(any(byte[].class), eq("good"))).thenReturn(true);
        when(paymentRepository.findByRazorpayOrderId("order_1")).thenReturn(Optional.of(payment));

        paymentService.handleWebhook(webhookBody("payment.failed", 25000), "good");

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(payment.getBooking().getStatus()).isEqualTo(BookingStatus.PENDING);
    }

    @Test
    void webhookForAnUnknownOrderIsIgnoredQuietly() {
        when(signatureVerifier.isValidWebhookSignature(any(byte[].class), eq("good"))).thenReturn(true);
        when(paymentRepository.findByRazorpayOrderId("order_1")).thenReturn(Optional.empty());

        paymentService.handleWebhook(webhookBody("payment.captured", 25000), "good");

        verifyNoInteractions(razorpayClient);
    }
}