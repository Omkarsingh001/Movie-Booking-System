package com.moviebooking.movie_booking_backend.service;

import com.moviebooking.movie_booking_backend.dto.*;
import com.moviebooking.movie_booking_backend.entity.Booking;

public interface PaymentService {

    OrderResponse createOrder(Long userId, CreateOrderRequest request);
    PaymentResultResponse verifyPayment(Long userId, VerifyPaymentRequest request);
    void recordFailure(Long userId, PaymentFailureRequest request);
    void handleWebhook(byte[] rawBody, String signature);
    void refundBookingPayment(Booking booking);
}
