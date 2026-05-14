package com.parkease.payment.service.impl;

import com.parkease.payment.dto.request.CreateOrderRequest;
import com.parkease.payment.dto.request.VerifyPaymentRequest;
import com.parkease.payment.dto.response.PaymentResponse;
import com.parkease.payment.entity.Payment;
import com.parkease.payment.enums.PaymentMode;
import com.parkease.payment.enums.PaymentStatus;
import com.parkease.payment.exception.PaymentAlreadyProcessedException;
import com.parkease.payment.exception.PaymentNotFoundException;
import com.parkease.payment.exception.SignatureVerificationException;
import com.parkease.payment.feign.client.AuthFeignClient;
import com.parkease.payment.feign.client.BookingFeignClient;
import com.parkease.payment.feign.dto.BookingResponse;
import com.parkease.payment.feign.dto.UserResponse;
import com.parkease.payment.messaging.PaymentEventPublisher;
import com.parkease.payment.repository.PaymentRepository;
import com.parkease.payment.util.RazorpaySignatureUtil;
import com.razorpay.*;
import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PaymentServiceImpl Unit Tests")
class PaymentServiceImplTest {

    @Mock private PaymentRepository paymentRepository;
    @Mock private RazorpayClient razorpayClient;
    @Mock private RazorpaySignatureUtil signatureUtil;
    @Mock private PaymentEventPublisher eventPublisher;
    @Mock private BookingFeignClient bookingFeignClient;
    @Mock private AuthFeignClient authFeignClient;

    @Mock private OrderClient orderClient;
    @Mock private PaymentClient paymentClient;

    @InjectMocks
    private PaymentServiceImpl paymentService;

    private CreateOrderRequest createRequest;
    private VerifyPaymentRequest verifyRequest;
    private Payment payment;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(paymentService, "razorpayKeyId", "rzp_test_key");
        ReflectionTestUtils.setField(paymentService, "currency", "INR");
        ReflectionTestUtils.setField(paymentService, "receiptPrefix", "PKSE");

        createRequest = new CreateOrderRequest();
        createRequest.setBookingId(1L);
        createRequest.setUserId(1L);
        createRequest.setAmount(100.0);
        createRequest.setMode(PaymentMode.CARD);

        verifyRequest = new VerifyPaymentRequest();
        verifyRequest.setPaymentId(1L);
        verifyRequest.setRazorpayOrderId("order_xyz");
        verifyRequest.setRazorpayPaymentId("pay_xyz");
        verifyRequest.setRazorpaySignature("sig_xyz");

        payment = Payment.builder()
                .id(1L).bookingId(1L).userId(1L).amount(100.0)
                .status(PaymentStatus.ORDER_CREATED)
                .razorpayOrderId("order_xyz")
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("Create Order - Booking Not Found")
    void createOrder_BookingNotFound_ThrowsException() {
        when(bookingFeignClient.getBookingById(anyLong())).thenThrow(new RuntimeException("Not Found"));
        assertThrows(PaymentNotFoundException.class, () -> paymentService.createOrder(createRequest));
    }

    @Test
    @DisplayName("Create Order - Payment Already Processed")
    void createOrder_AlreadyPaid_ThrowsException() {
        payment.setStatus(PaymentStatus.PAID);
        when(bookingFeignClient.getBookingById(anyLong())).thenReturn(new BookingResponse());
        when(paymentRepository.findByBookingId(anyLong())).thenReturn(Optional.of(payment));

        assertThrows(PaymentAlreadyProcessedException.class, () -> paymentService.createOrder(createRequest));
    }

    @Test
    @DisplayName("Verify Payment - Signature Mismatch")
    void verifyPayment_SignatureMismatch_SetsFailed() {
        when(paymentRepository.findById(anyLong())).thenReturn(Optional.of(payment));
        when(signatureUtil.verifyPaymentSignature(any(), any(), any())).thenReturn(false);
        when(authFeignClient.getUserById(anyLong())).thenReturn(UserResponse.builder().id(1L).build());

        assertThrows(SignatureVerificationException.class, () -> paymentService.verifyAndProcessPayment(verifyRequest));
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.FAILED);
    }


    @Test
    @DisplayName("Generate Receipt - Unpaid Fails")
    void generateReceipt_Unpaid_ThrowsException() {
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
        assertThrows(PaymentNotFoundException.class, () -> paymentService.generateReceipt(1L));
    }

}
