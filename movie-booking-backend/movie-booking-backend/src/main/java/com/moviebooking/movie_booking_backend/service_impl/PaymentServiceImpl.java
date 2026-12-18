package com.moviebooking.movie_booking_backend.service_impl;


import com.moviebooking.movie_booking_backend.dto.*;
import com.moviebooking.movie_booking_backend.entity.Booking;
import com.moviebooking.movie_booking_backend.entity.BookingStatus;
import com.moviebooking.movie_booking_backend.entity.Payment;
import com.moviebooking.movie_booking_backend.entity.PaymentStatus;
import com.moviebooking.movie_booking_backend.exception.BadRequestException;
import com.moviebooking.movie_booking_backend.exception.ConflictException;
import com.moviebooking.movie_booking_backend.exception.PaymentGatewayException;
import com.moviebooking.movie_booking_backend.exception.ResourceNotFoundException;
import com.moviebooking.movie_booking_backend.payment.RazorpayClient;
import com.moviebooking.movie_booking_backend.payment.SignatureVerifier;
import com.moviebooking.movie_booking_backend.repository.BookingRepository;
import com.moviebooking.movie_booking_backend.repository.PaymentRepository;
import com.moviebooking.movie_booking_backend.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements PaymentService {

    private static final long PAYMENT_WINDOW_MINUTES = 10;
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final RazorpayClient razorpayClient;
    private final SignatureVerifier signatureVerifier;

    // ---------- 1. create the Razorpay order ----------

    @Override
    @Transactional
    public OrderResponse createOrder(Long userId, CreateOrderRequest request) {
        Booking booking = bookingRepository.findByIdAndUserId(request.getBookingId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + request.getBookingId()));

        LocalDateTime now = LocalDateTime.now();
        if (booking.getStatus() != BookingStatus.PENDING || !booking.getHoldExpiresAt().isAfter(now)) {
            throw new ConflictException("This booking is no longer waiting for payment");
        }

        // a retry reuses the order that is still open
        Optional<Payment> open = paymentRepository
                .findFirstByBookingIdAndStatusOrderByIdDesc(booking.getId(), PaymentStatus.CREATED);
        if (open.isPresent()) {
            return toOrderResponse(open.get());
        }

        boolean firstAttempt = !paymentRepository.existsByBookingId(booking.getId());

        // the amount comes from OUR database, never from the request
        long amountPaise = toPaise(booking.getTotalAmount());
        Map<String, String> notes = Map.of(
                "bookingId", String.valueOf(booking.getId()),
                "userId", String.valueOf(userId));
        Map<String, Object> order = razorpayClient.createOrder(amountPaise, booking.getReference(), notes);

        Object orderId = order == null ? null : order.get("id");
        if (!(orderId instanceof String razorpayOrderId)) {
            throw new PaymentGatewayException("Razorpay did not return an order id");
        }

        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setRazorpayOrderId(razorpayOrderId);
        payment.setAmount(booking.getTotalAmount());
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.CREATED);
        paymentRepository.save(payment);

        // give the customer a fair window to pay (only on the first attempt, so it can't be abused)
        if (firstAttempt) {
            LocalDateTime minimum = now.plusMinutes(PAYMENT_WINDOW_MINUTES);
            if (booking.getHoldExpiresAt().isBefore(minimum)) {
                booking.setHoldExpiresAt(minimum);
            }
        }

        return toOrderResponse(payment);
    }

    // ---------- 2. verify after the Razorpay popup ----------

    @Override
    @Transactional
    public PaymentResultResponse verifyPayment(Long userId, VerifyPaymentRequest request) {
        Payment payment = paymentRepository.findByRazorpayOrderId(request.getRazorpayOrderId())
                .filter(p -> p.getBooking().getUser().getId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Payment order not found"));

        // check 1: the signature proves the message really came from Razorpay
        if (!signatureVerifier.isValidPaymentSignature(
                request.getRazorpayOrderId(), request.getRazorpayPaymentId(), request.getRazorpaySignature())) {
            throw new BadRequestException("Payment signature verification failed");
        }

        // check 2: never trust the browser, ask Razorpay what really happened
        Map<String, Object> razorpayPayment = razorpayClient.fetchPayment(request.getRazorpayPaymentId());

        if (!request.getRazorpayOrderId().equals(razorpayPayment.get("order_id"))) {
            throw new BadRequestException("This payment does not belong to the order");
        }
        long paidPaise = ((Number) razorpayPayment.get("amount")).longValue();
        if (paidPaise != toPaise(payment.getAmount())) {
            throw new BadRequestException("The paid amount does not match the order");
        }

        String status = String.valueOf(razorpayPayment.get("status"));
        if ("authorized".equals(status)) {
            // authorised but not captured yet: capture it now
            razorpayPayment = razorpayClient.capturePayment(request.getRazorpayPaymentId(), paidPaise);
            status = String.valueOf(razorpayPayment.get("status"));
        }
        if (!"captured".equals(status)) {
            throw new ConflictException("The payment is not completed yet (status: " + status + ")");
        }

        confirmPaid(payment, request.getRazorpayPaymentId());

        Booking booking = payment.getBooking();
        return new PaymentResultResponse(booking.getId(), booking.getStatus(), payment.getStatus());
    }

    // ---------- 3. the browser reports a failed attempt ----------

    @Override
    @Transactional
    public void recordFailure(Long userId, PaymentFailureRequest request) {
        paymentRepository.findByRazorpayOrderId(request.getRazorpayOrderId())
                .filter(p -> p.getBooking().getUser().getId().equals(userId))
                .ifPresent(p -> markFailed(p, request.getReason()));
    }

    // ---------- 4. Razorpay calls us (webhook) ----------

    @Override
    @Transactional
    public void handleWebhook(byte[] rawBody, String signature) {
        if (!signatureVerifier.isValidWebhookSignature(rawBody, signature)) {
            throw new BadRequestException("Invalid webhook signature");
        }

        Map<String, Object> event = parseJson(rawBody);
        String type = event.get("event") instanceof String s ? s : null;
        Map<String, Object> entity = paymentEntity(event);
        if (type == null || entity == null) {
            return;   // an event we don't care about
        }

        String orderId = String.valueOf(entity.get("order_id"));
        String paymentId = String.valueOf(entity.get("id"));

        paymentRepository.findByRazorpayOrderId(orderId).ifPresent(payment -> {
            switch (type) {
                case "payment.captured", "order.paid" -> {
                    long paidPaise = entity.get("amount") instanceof Number n ? n.longValue() : -1;
                    if (paidPaise != toPaise(payment.getAmount())) {
                        log.warn("Webhook amount mismatch for order {}", orderId);
                        return;
                    }
                    confirmPaid(payment, paymentId);
                }
                case "payment.failed" -> markFailed(payment,
                        entity.get("error_description") instanceof String d ? d : null);
                default -> { }   // ignore other events
            }
        });
    }

    // ---------- 5. refunds (used by cancellation too) ----------

    @Override
    @Transactional
    public void refundBookingPayment(Booking booking) {
        Payment payment = paymentRepository
                .findFirstByBookingIdAndStatusInOrderByIdDesc(booking.getId(), List.of(PaymentStatus.PAID))
                .orElseThrow(() -> new ConflictException("No paid payment was found for this booking"));
        refundPayment(payment, "Cancelled by customer");
    }

    // ---------- helpers ----------

    // used by BOTH verify and the webhook, so a duplicate callback does nothing the second time
    private void confirmPaid(Payment payment, String razorpayPaymentId) {
        if (payment.getStatus() == PaymentStatus.PAID || payment.getStatus() == PaymentStatus.REFUNDED) {
            return;
        }

        Booking booking = payment.getBooking();
        payment.setRazorpayPaymentId(razorpayPaymentId);
        payment.setPaidAt(LocalDateTime.now());
        payment.setStatus(PaymentStatus.PAID);

        if (booking.getStatus() == BookingStatus.PENDING) {
            booking.setStatus(BookingStatus.CONFIRMED);   // the seats stay locked, now shown as BOOKED
        } else {
            // money arrived but the booking can't be honoured (expired, released, or already paid)
            refundPayment(payment, "Booking no longer available");
        }
    }

    private void refundPayment(Payment payment, String reason) {
        Map<String, String> notes = Map.of(
                "reason", reason,
                "bookingReference", payment.getBooking().getReference());
        Map<String, Object> refund = razorpayClient.refundPayment(
                payment.getRazorpayPaymentId(), toPaise(payment.getAmount()), notes);

        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setRazorpayRefundId(refund.get("id") instanceof String id ? id : null);
        payment.setRefundedAt(LocalDateTime.now());
    }

    private void markFailed(Payment payment, String reason) {
        if (payment.getStatus() == PaymentStatus.CREATED) {
            String text = (reason == null || reason.isBlank()) ? "Payment failed" : reason;
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason(text.substring(0, Math.min(text.length(), 250)));
        }
    }

    private OrderResponse toOrderResponse(Payment payment) {
        return new OrderResponse(
                razorpayClient.getKeyId(),
                payment.getRazorpayOrderId(),
                toPaise(payment.getAmount()),
                payment.getCurrency(),
                payment.getBooking().getId(),
                payment.getBooking().getReference());
    }

    // Razorpay amounts are in the smallest unit: INR 250.00 -> 25000 paise
    private long toPaise(BigDecimal amount) {
        return amount.multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).longValueExact();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseJson(byte[] body) {
        try {
            return JSON.readValue(body, Map.class);
        } catch (RuntimeException e) {
            throw new BadRequestException("Malformed webhook body");
        }
    }

    // webhook JSON: { "payload": { "payment": { "entity": { ... } } } }
    @SuppressWarnings("unchecked")
    private Map<String, Object> paymentEntity(Map<String, Object> event) {
        if (event.get("payload") instanceof Map<?, ?> payload
                && payload.get("payment") instanceof Map<?, ?> payment
                && payment.get("entity") instanceof Map<?, ?> entity) {
            return (Map<String, Object>) entity;
        }
        return null;
    }
}
