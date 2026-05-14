package com.parkease.payment.controller;

import com.parkease.payment.dto.request.*;
import com.parkease.payment.dto.response.*;
import com.parkease.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Payment REST Controller
 * Base URL: /api/v1/payments
 *
 * RAZORPAY FLOW:
 * ─────────────
 * 1. POST /create-order → get razorpayOrderId + keyId
 * 2. Frontend opens Razorpay modal with these values
 * 3. User pays → Razorpay sends orderId + paymentId + signature
 * 4. POST /verify → backend verifies signature → PAID or FAILED

 */
@RestController
@RequestMapping("/api/v1/payments")
@Tag(name = "Payments",
     description = "Real Razorpay payment processing")
public class PaymentController {

    private static final Logger logger =
        LoggerFactory.getLogger(PaymentController.class);

    @Autowired
    private PaymentService paymentService;

    // ── POST /create-order — Step 1 ───────────────────────────────
    @PostMapping("/create-order")
    @Operation(
        summary = "Step 1: Create Razorpay order",
        description = """
            Creates a Razorpay order and returns razorpayOrderId + keyId.
            
            Frontend uses these to open Razorpay payment modal:
```javascript
            var rzp = new Razorpay({
                key: response.razorpayKeyId,
                order_id: response.razorpayOrderId,
                amount: response.amountInPaise,
                handler: function(response) {
                    // Call /verify with these values
                }
            });
            rzp.open();
```
            """
    )
    public ResponseEntity<CreateOrderResponse> createOrder(
            @Valid @RequestBody CreateOrderRequest request) {

        logger.info("Create order for booking: {}", request.getBookingId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(paymentService.createOrder(request));
    }

    // ── POST /verify — Step 2 ─────────────────────────────────────
    @PostMapping("/verify")
    @Operation(
        summary = "Step 2: Verify Razorpay signature and confirm payment",
        description = """
            After user completes payment in Razorpay modal,
            frontend receives 3 values from Razorpay:
            - razorpayOrderId
            - razorpayPaymentId
            - razorpaySignature
            
            Send ALL THREE to this endpoint for server-side verification.
            Never skip this step — it prevents payment fraud.
            
            Returns PAID if valid, throws 401 if signature is invalid.
            """
    )
    public ResponseEntity<PaymentResponse> verifyPayment(
            @Valid @RequestBody VerifyPaymentRequest request) {

        logger.info("Verify payment for order: {}",
                request.getRazorpayOrderId());
        return ResponseEntity.ok(
                paymentService.verifyAndProcessPayment(request));
    }


    // ── GET /{id} — Get by ID ─────────────────────────────────────
    @GetMapping("/{id}")
    @Operation(summary = "Get payment details by ID")
    public ResponseEntity<PaymentResponse> getPaymentById(
            @PathVariable Long id) {
        return ResponseEntity.ok(paymentService.getPaymentById(id));
    }

    // ── GET /booking/{bookingId} — Get by booking ─────────────────
    @GetMapping("/booking/{bookingId}")
    @Operation(summary = "Get payment by booking ID")
    public ResponseEntity<PaymentResponse> getPaymentByBookingId(
            @PathVariable Long bookingId) {
        return ResponseEntity.ok(
                paymentService.getPaymentByBookingId(bookingId));
    }

    // ── GET /my — Current user's payments ─────────────────────────
    @GetMapping("/my")
    @Operation(summary = "Get all payments for current user")
    public ResponseEntity<List<PaymentResponse>> getMyPayments(
            @RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(paymentService.getPaymentsByUser(userId));
    }

    // ── GET /all — All payments (Admin) ───────────────────────────
    @GetMapping("/all")
    @Operation(summary = "Get all payments (Admin only)")
    public ResponseEntity<List<PaymentResponse>> getAllPayments(
            @RequestHeader("X-User-Role") String role) {

        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(paymentService.getAllPayments());
    }

    // ── GET /{id}/status — Payment status ─────────────────────────
    @GetMapping("/{id}/status")
    @Operation(summary = "Get payment status")
    public ResponseEntity<Map<String, String>> getStatus(
            @PathVariable Long id) {
        return ResponseEntity.ok(
            Map.of("status", paymentService.getPaymentStatus(id)));
    }

    // ── GET /{id}/receipt — Receipt ───────────────────────────────
    @GetMapping("/{id}/receipt")
    @Operation(summary = "Generate payment receipt")
    public ResponseEntity<PaymentReceiptResponse> generateReceipt(
            @PathVariable Long id) {
        return ResponseEntity.ok(paymentService.generateReceipt(id));
    }

    // ── GET /revenue/lot/{lotId} — Lot revenue ────────────────────
    @GetMapping("/revenue/lot/{lotId}")
    @Operation(summary = "Get total revenue for a lot (Manager/Admin)")
    public ResponseEntity<Map<String, Object>> getLotRevenue(
            @PathVariable Long lotId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime to,
            @RequestHeader("X-User-Role") String role) {

        if (!"MANAGER".equals(role) && !"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        Double revenue = (from != null && to != null)
                ? paymentService.getTotalRevenueByLotAndDateRange(
                    lotId, from, to)
                : paymentService.getTotalRevenueByLot(lotId);

        return ResponseEntity.ok(Map.of(
            "lotId",    lotId,
            "revenue",  revenue,
            "currency", "INR"
        ));
    }

    // ── GET /revenue/lot/{lotId}/daily — Daily breakdown ──────────
    @GetMapping("/revenue/lot/{lotId}/daily")
    @Operation(summary = "Get daily revenue breakdown for a lot")
    public ResponseEntity<List<Map<String, Object>>> getDailyRevenue(
            @PathVariable Long lotId,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime from,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime to,
            @RequestHeader("X-User-Role") String role) {

        if (!"MANAGER".equals(role) && !"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(
                paymentService.getDailyRevenueByLot(lotId, from, to));
    }

    // ── GET /revenue/platform — Platform revenue (Admin) ──────────
    @GetMapping("/revenue/platform")
    @Operation(summary = "Get platform total revenue (Admin only)")
    public ResponseEntity<Map<String, Object>> getPlatformRevenue(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime to,
            @RequestHeader("X-User-Role") String role) {

        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        Double revenue = (from != null && to != null)
                ? paymentService.getPlatformRevenueByDateRange(from, to)
                : paymentService.getPlatformTotalRevenue();

        return ResponseEntity.ok(Map.of(
            "totalRevenue", revenue,
            "currency",     "INR"
        ));
    }
}