package com.moviebooking.movie_booking_backend.controller;

import com.moviebooking.movie_booking_backend.dto.*;
import com.moviebooking.movie_booking_backend.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/orders")
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody CreateOrderRequest request,
                                                     @AuthenticationPrincipal Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.createOrder(userId, request));
    }

    @PostMapping("/verify")
    public ResponseEntity<PaymentResultResponse> verify(@Valid @RequestBody VerifyPaymentRequest request,
                                                        @AuthenticationPrincipal Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        return ResponseEntity.ok(paymentService.verifyPayment(userId, request));
    }

    @PostMapping("/failure")
    public ResponseEntity<Void> reportFailure(@Valid @RequestBody PaymentFailureRequest request,
                                              @AuthenticationPrincipal Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        paymentService.recordFailure(userId, request);
        return ResponseEntity.noContent().build();
    }

    // called by Razorpay's servers: no login token, protected by the signature instead
    @PostMapping("/webhook")
    public ResponseEntity<Void> webhook(@RequestBody byte[] rawBody,
                                        @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {
        paymentService.handleWebhook(rawBody, signature);
        return ResponseEntity.ok().build();
    }
}
