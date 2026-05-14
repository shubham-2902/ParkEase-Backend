package com.parkease.payment.service;

import com.parkease.payment.dto.request.*;
import com.parkease.payment.dto.response.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface PaymentService {

    // Step 1: Create Razorpay order
    CreateOrderResponse createOrder(CreateOrderRequest request);

    // Step 2: Verify Razorpay signature after payment
    PaymentResponse verifyAndProcessPayment(VerifyPaymentRequest request);


    // Internal — called by RabbitMQ consumer
    void processCheckoutPayment(Long bookingId, Long userId,
                                 Long lotId, Long vehicleId,
                                 Double amount);


    // Read operations
    PaymentResponse           getPaymentById(Long paymentId);
    PaymentResponse           getPaymentByBookingId(Long bookingId);
    List<PaymentResponse>     getPaymentsByUser(Long userId);
    List<PaymentResponse>     getAllPayments();
    String                    getPaymentStatus(Long paymentId);

    // Receipt
    PaymentReceiptResponse    generateReceipt(Long paymentId);

    // Revenue
    Double                    getTotalRevenueByLot(Long lotId);
    Double                    getTotalRevenueByLotAndDateRange(
                                  Long lotId,
                                  LocalDateTime from,
                                  LocalDateTime to);
    Double                    getPlatformTotalRevenue();
    Double                    getPlatformRevenueByDateRange(
                                  LocalDateTime from,
                                  LocalDateTime to);
    List<Map<String, Object>> getDailyRevenueByLot(
                                  Long lotId,
                                  LocalDateTime from,
                                  LocalDateTime to);
}