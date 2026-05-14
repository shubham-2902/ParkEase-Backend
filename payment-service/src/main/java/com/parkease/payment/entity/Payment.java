package com.parkease.payment.entity;

import com.parkease.payment.enums.PaymentMode;
import com.parkease.payment.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Payment Entity — stores complete Razorpay transaction details.
 *
 * Razorpay Flow:
 * 1. Backend creates order → razorpayOrderId stored
 * 2. Frontend completes payment → razorpayPaymentId received
 * 3. Backend verifies signature → status set to PAID or FAILED
 */
@Entity
@Table(
    name = "payments",
    indexes = {
        @Index(name = "idx_booking_id",        columnList = "bookingId"),
        @Index(name = "idx_user_id",           columnList = "userId"),
        @Index(name = "idx_status",            columnList = "status"),
        @Index(name = "idx_razorpay_order_id", columnList = "razorpayOrderId"),
        @Index(name = "idx_razorpay_pay_id",   columnList = "razorpayPaymentId"),
        @Index(name = "idx_paid_at",           columnList = "paidAt")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // FK to booking-service Booking
    @Column(nullable = false, unique = true)
    private Long bookingId;

    // FK to auth-service User
    @Column(nullable = false)
    private Long userId;

    // FK to parkinglot-service ParkingLot
    @Column(nullable = false)
    private Long lotId;

    // FK to vehicle-service Vehicle
    @Column(nullable = false)
    private Long vehicleId;

    // Amount in INR (human readable, e.g. 150.00)
    @Column(nullable = false)
    private Double amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private PaymentStatus status = PaymentStatus.ORDER_CREATED;

    @Enumerated(EnumType.STRING)
    private PaymentMode mode;

    @Column(nullable = false)
    @Builder.Default
    private String currency = "INR";

    private String description;

    // ── Razorpay Specific Fields ───────────────────────────────

    // Step 1: Order ID from Razorpay (e.g. order_ABC123)
    @Column(unique = true)
    private String razorpayOrderId;

    // Step 2: Payment ID from Razorpay after frontend payment
    // (e.g. pay_XYZ789)
    @Column(unique = true)
    private String razorpayPaymentId;

    // Step 3: Signature received from Razorpay after payment
    // Stored for audit — verified before marking PAID
    @Column(columnDefinition = "TEXT")
    private String razorpaySignature;


    // ── Timestamps ─────────────────────────────────────────────

    // Set when status becomes PAID
    private LocalDateTime paidAt;


    // ── Gateway Response (for debugging) ───────────────────────
    @Column(columnDefinition = "TEXT")
    private String gatewayResponse;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}