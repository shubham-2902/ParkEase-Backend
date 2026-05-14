package com.parkease.payment.service.impl;

import com.parkease.payment.dto.request.*;
import com.parkease.payment.dto.response.*;
import com.parkease.payment.entity.Payment;
import com.parkease.payment.enums.PaymentMode;
import com.parkease.payment.enums.PaymentStatus;
import com.parkease.payment.exception.*;
import com.parkease.payment.feign.client.AuthFeignClient;
import com.parkease.payment.feign.client.BookingFeignClient;
import com.parkease.payment.feign.dto.BookingResponse;
import com.parkease.payment.feign.dto.UserResponse;
import com.parkease.payment.messaging.PaymentEventPublisher;
import com.parkease.payment.repository.PaymentRepository;
import com.parkease.payment.service.PaymentService;
import com.parkease.payment.util.RazorpaySignatureUtil;
import com.razorpay.Order;
import com.razorpay.Refund;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
@Transactional
public class PaymentServiceImpl implements PaymentService {

    private static final Logger logger =
        LoggerFactory.getLogger(PaymentServiceImpl.class);

    @Autowired private PaymentRepository     paymentRepository;
    @Autowired private RazorpayClient        razorpayClient;
    @Autowired private RazorpaySignatureUtil  signatureUtil;
    @Autowired private PaymentEventPublisher  eventPublisher;
    @Autowired private BookingFeignClient     bookingFeignClient;
    @Autowired private AuthFeignClient        authFeignClient;

    @Value("${razorpay.key-id}")
    private String razorpayKeyId;

    @Value("${razorpay.currency:INR}")
    private String currency;

    @Value("${razorpay.receipt-prefix:PKSE}")
    private String receiptPrefix;

    // ── STEP 1: CREATE RAZORPAY ORDER ─────────────────────────────
    /**
     * Creates a Razorpay order.
     *
     * What happens:
     * 1. Verify booking exists via Feign
     * 2. Check no duplicate payment for this booking
     * 3. Call Razorpay Orders API to create order
     * 4. Save payment record with ORDER_CREATED status
     * 5. Return razorpayOrderId + keyId to frontend
     *
     * Frontend uses these to open Razorpay payment modal.
     */
    @Override
    public CreateOrderResponse createOrder(CreateOrderRequest request) {
        logger.info("Creating Razorpay order for booking: {}",
                request.getBookingId());

        // Verify booking exists via Feign (payment depends on booking)
        BookingResponse booking;
        try {
            booking = bookingFeignClient
                    .getBookingById(request.getBookingId());
        } catch (Exception e) {
            throw new PaymentNotFoundException(
                "Booking not found: " + request.getBookingId());
        }

        // Prevent duplicate payment for same booking
        paymentRepository.findByBookingId(request.getBookingId())
                .ifPresent(existing -> {
                    if (existing.getStatus() == PaymentStatus.PAID) {
                        throw new PaymentAlreadyProcessedException(
                            "Payment already completed for booking: "
                                + request.getBookingId());
                    }
                });

        // Convert INR to paise (Razorpay works in smallest currency unit)
        // ₹150.00 → 15000 paise
        long amountInPaise = Math.round(request.getAmount() * 100);

        // Build Razorpay order request
        JSONObject orderRequest = new JSONObject();
        orderRequest.put("amount",   amountInPaise);
        orderRequest.put("currency", currency);
        orderRequest.put("receipt",
            receiptPrefix + "-" + request.getBookingId());
        orderRequest.put("payment_capture", 1); // Auto-capture payment

        // Optional: Add notes for Razorpay dashboard
        JSONObject notes = new JSONObject();
        notes.put("bookingId", request.getBookingId());
        notes.put("userId",    request.getUserId());
        notes.put("lotId",     request.getLotId());
        orderRequest.put("notes", notes);

        // Create order via Razorpay API
        Order razorpayOrder;
        try {
            razorpayOrder = razorpayClient.orders.create(orderRequest);
            logger.info("Razorpay order created: {}",
                (Object)razorpayOrder.get("id"));
        } catch (RazorpayException e) {
            logger.error("Razorpay order creation failed: {}",
                e.getMessage());
            throw new RuntimeException(
                "Failed to create payment order: " + e.getMessage());
        }

        // Save payment record in DB
        Payment payment = Payment.builder()
                .bookingId(request.getBookingId())
                .userId(request.getUserId())
                .lotId(request.getLotId())
                .vehicleId(request.getVehicleId())
                .amount(request.getAmount())
                .status(PaymentStatus.ORDER_CREATED)
                .mode(request.getMode() != null
                    ? request.getMode() : PaymentMode.CARD)
                .currency(currency)
                .description(request.getDescription() != null
                    ? request.getDescription()
                    : "Parking fee for booking #" + request.getBookingId())
                .razorpayOrderId(razorpayOrder.get("id"))
                .gatewayResponse(razorpayOrder.toString())
                .build();

        Payment saved = paymentRepository.save(payment);

        // Publish order created event
        UserResponse user = getUserInfo(saved.getUserId());
        eventPublisher.publishPaymentEvent(
            saved, "PAYMENT_ORDER_CREATED", user.getEmail(), user.getPhone());

        logger.info("Payment record {} saved with order {}",
            saved.getId(), saved.getRazorpayOrderId());

        return CreateOrderResponse.builder()
                .paymentId(saved.getId())
                .razorpayOrderId(saved.getRazorpayOrderId())
                .razorpayKeyId(razorpayKeyId)
                .amount(request.getAmount())
                .amountInPaise(amountInPaise)
                .currency(currency)
                .description(saved.getDescription())
                .status(saved.getStatus().name())
                .build();
    }

    // ── STEP 2: VERIFY PAYMENT SIGNATURE ──────────────────────────
    /**
     * Verifies Razorpay signature and marks payment as PAID or FAILED.
     *
     * What happens:
     * 1. Frontend sends: razorpayOrderId, razorpayPaymentId, signature
     * 2. We find the payment record by razorpayOrderId
     * 3. Regenerate HMAC SHA256 signature server-side
     * 4. Compare with received signature
     * 5. If match → mark PAID, set paidAt, publish success event
     * 6. If no match → mark FAILED, publish failed event, throw exception
     *
     * SECURITY: Never skip this step.
     */
    @Override
    public PaymentResponse verifyAndProcessPayment(
            VerifyPaymentRequest request) {

        logger.info("Verifying payment for order: {}",
                request.getRazorpayOrderId());

        // Find payment by internal ID
        Payment payment = findPaymentOrThrow(request.getPaymentId());

        // Guard: Already processed
        if (payment.getStatus() == PaymentStatus.PAID) {
            throw new PaymentAlreadyProcessedException(
                "Payment already verified and paid: " + payment.getId());
        }

        // ── CRITICAL SECURITY STEP: Verify signature ──────────────
        boolean isSignatureValid = signatureUtil.verifyPaymentSignature(
            request.getRazorpayOrderId(),
            request.getRazorpayPaymentId(),
            request.getRazorpaySignature()
        );

        if (!isSignatureValid) {
            // Mark as FAILED — potential fraud attempt
            payment.setStatus(PaymentStatus.FAILED);
            payment.setRazorpayPaymentId(request.getRazorpayPaymentId());
            payment.setRazorpaySignature(request.getRazorpaySignature());
            payment.setGatewayResponse(
                "{\"error\":\"signature_verification_failed\"}");
            paymentRepository.save(payment);

            logger.error("SECURITY ALERT: Invalid Razorpay signature " +
                "for order: {}", request.getRazorpayOrderId());

            // Publish failure event
            UserResponse user = getUserInfo(payment.getUserId());
            eventPublisher.publishPaymentEvent(payment, "PAYMENT_FAILED", user.getEmail(), user.getPhone());

            throw new SignatureVerificationException(
                "Payment verification failed: Invalid signature. " +
                "This payment has been marked as failed.");
        }

        // ── Signature valid — mark as PAID ─────────────────────────
        payment.setStatus(PaymentStatus.PAID);
        payment.setRazorpayPaymentId(request.getRazorpayPaymentId());
        payment.setRazorpaySignature(request.getRazorpaySignature());
        payment.setPaidAt(LocalDateTime.now());
        payment.setGatewayResponse(
            "{\"status\":\"captured\"," +
            "\"payment_id\":\"" + request.getRazorpayPaymentId() + "\"}");

        Payment saved = paymentRepository.save(payment);

        // Publish success event → notification-service sends receipt
        UserResponse user = getUserInfo(saved.getUserId());
        eventPublisher.publishPaymentEvent(saved, "PAYMENT_SUCCESS", user.getEmail(), user.getPhone());

        logger.info("Payment {} verified and marked PAID. " +
            "Razorpay Payment ID: {}",
            saved.getId(), saved.getRazorpayPaymentId());

        return mapToResponse(saved);
    }


    // ── INTERNAL: Called by RabbitMQ consumer on checkout ─────────
    /**
     * Auto-creates payment order when booking-service publishes
     * BOOKING_CHECKED_OUT event.
     *
     * In Razorpay flow, this creates the order automatically.
     * Driver then completes payment on frontend.
     */
    @Override
    public void processCheckoutPayment(Long bookingId,
                                        Long userId,
                                        Long lotId,
                                        Long vehicleId,
                                        Double amount) {
        logger.info("Auto-creating order for checkout booking: {}",
                bookingId);

        // Skip if payment already exists
        if (paymentRepository.findByBookingId(bookingId).isPresent()) {
            logger.info("Payment already exists for booking {}, skipping",
                bookingId);
            return;
        }

        CreateOrderRequest request = new CreateOrderRequest();
        request.setBookingId(bookingId);
        request.setUserId(userId);
        request.setLotId(lotId);
        request.setVehicleId(vehicleId);
        request.setAmount(amount);
        request.setMode(PaymentMode.CARD);
        request.setDescription("Parking fee for booking #" + bookingId);

        try {
            CreateOrderResponse response = createOrder(request);
            logger.info("Auto-created order {} for booking {}",
                response.getRazorpayOrderId(), bookingId);
        } catch (Exception e) {
            logger.error("Auto order creation failed for booking {}: {}",
                bookingId, e.getMessage());
        }
    }


    // ── READ OPERATIONS ───────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getPaymentById(Long paymentId) {
        return mapToResponse(findPaymentOrThrow(paymentId));
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getPaymentByBookingId(Long bookingId) {
        return mapToResponse(
            paymentRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new PaymentNotFoundException(
                    "No payment for booking: " + bookingId)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentsByUser(Long userId) {
        return paymentRepository.findByUserId(userId)
                .stream().map(this::mapToResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentResponse> getAllPayments() {
        return paymentRepository.findAll()
                .stream().map(this::mapToResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public String getPaymentStatus(Long paymentId) {
        return findPaymentOrThrow(paymentId).getStatus().name();
    }

    // ── RECEIPT GENERATION ────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public PaymentReceiptResponse generateReceipt(Long paymentId) {
        Payment payment = findPaymentOrThrow(paymentId);

        if (payment.getStatus() != PaymentStatus.PAID) {
            throw new PaymentNotFoundException(
                "Cannot generate receipt for unpaid payment: "
                    + paymentId);
        }

        String receiptNumber = String.format("%s-%s-%06d",
            receiptPrefix,
            LocalDateTime.now().getYear(),
            payment.getId()
        );

        return PaymentReceiptResponse.builder()
                .receiptNumber(receiptNumber)
                .generatedAt(LocalDateTime.now())
                .paymentId(payment.getId())
                .bookingId(payment.getBookingId())
                .razorpayOrderId(payment.getRazorpayOrderId())
                .razorpayPaymentId(payment.getRazorpayPaymentId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .mode(payment.getMode())
                .paidAt(payment.getPaidAt())
                .userId(payment.getUserId())
                .lotId(payment.getLotId())
                .status(payment.getStatus().name())
                .build();
    }

    // ── REVENUE ANALYTICS ─────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public Double getTotalRevenueByLot(Long lotId) {
        return paymentRepository.sumRevenueByLotId(lotId);
    }

    @Override
    @Transactional(readOnly = true)
    public Double getTotalRevenueByLotAndDateRange(Long lotId,
                                                    LocalDateTime from,
                                                    LocalDateTime to) {
        return paymentRepository
                .sumRevenueByLotIdAndDateRange(lotId, from, to);
    }

    @Override
    @Transactional(readOnly = true)
    public Double getPlatformTotalRevenue() {
        return paymentRepository.sumTotalRevenue();
    }

    @Override
    @Transactional(readOnly = true)
    public Double getPlatformRevenueByDateRange(LocalDateTime from,
                                                 LocalDateTime to) {
        return paymentRepository.sumTotalRevenueByDateRange(from, to);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getDailyRevenueByLot(
            Long lotId, LocalDateTime from, LocalDateTime to) {

        List<Object[]> results = paymentRepository
                .getDailyRevenueByLot(lotId, from, to);

        List<Map<String, Object>> daily = new ArrayList<>();
        for (Object[] row : results) {
            Map<String, Object> entry = new HashMap<>();
            entry.put("date",         row[0].toString());
            entry.put("dailyRevenue", row[1]);
            daily.add(entry);
        }
        return daily;
    }

    // ── PRIVATE HELPERS ───────────────────────────────────────────

    private Payment findPaymentOrThrow(Long paymentId) {
        return paymentRepository.findById(paymentId)
                .orElseThrow(() -> new PaymentNotFoundException(
                    "Payment not found with id: " + paymentId));
    }

    private PaymentResponse mapToResponse(Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId())
                .bookingId(payment.getBookingId())
                .userId(payment.getUserId())
                .lotId(payment.getLotId())
                .vehicleId(payment.getVehicleId())
                .amount(payment.getAmount())
                .status(payment.getStatus())
                .mode(payment.getMode())
                .currency(payment.getCurrency())
                .description(payment.getDescription())
                .razorpayOrderId(payment.getRazorpayOrderId())
                .razorpayPaymentId(payment.getRazorpayPaymentId())
                .paidAt(payment.getPaidAt())
                .createdAt(payment.getCreatedAt())
                .build();
    }

    private UserResponse getUserInfo(Long userId) {
        try {
            return authFeignClient.getUserById(userId);
        } catch (Exception e) {
            logger.warn("Failed to fetch user info for userId {}: {}", userId, e.getMessage());
            return UserResponse.builder()
                    .id(userId)
                    .email(null)
                    .phone(null)
                    .build();
        }
    }
}