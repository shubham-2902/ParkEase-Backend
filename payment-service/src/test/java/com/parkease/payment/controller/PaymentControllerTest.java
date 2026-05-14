package com.parkease.payment.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.parkease.payment.dto.request.CreateOrderRequest;
import com.parkease.payment.dto.request.VerifyPaymentRequest;
import com.parkease.payment.dto.response.CreateOrderResponse;
import com.parkease.payment.dto.response.PaymentResponse;
import com.parkease.payment.enums.PaymentMode;
import com.parkease.payment.enums.PaymentStatus;
import com.parkease.payment.service.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = PaymentController.class)
@AutoConfigureMockMvc(addFilters = false)
public class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PaymentService paymentService;

    private ObjectMapper objectMapper;
    private CreateOrderRequest createOrderRequest;
    private CreateOrderResponse createOrderResponse;
    private VerifyPaymentRequest verifyPaymentRequest;
    private PaymentResponse paymentResponse;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();

        createOrderRequest = new CreateOrderRequest();
        createOrderRequest.setBookingId(1L);
        createOrderRequest.setUserId(1L);
        createOrderRequest.setLotId(1L);
        createOrderRequest.setVehicleId(1L);
        createOrderRequest.setAmount(100.0);
        createOrderRequest.setMode(PaymentMode.CARD);

        createOrderResponse = CreateOrderResponse.builder()
                .paymentId(1L)
                .razorpayOrderId("order_xyz")
                .amount(100.0)
                .amountInPaise(10000L)
                .status("CREATED")
                .build();

        verifyPaymentRequest = new VerifyPaymentRequest();
        verifyPaymentRequest.setPaymentId(1L);
        verifyPaymentRequest.setRazorpayOrderId("order_xyz");
        verifyPaymentRequest.setRazorpayPaymentId("pay_xyz");
        verifyPaymentRequest.setRazorpaySignature("sig_xyz");

        paymentResponse = PaymentResponse.builder()
                .id(1L)
                .bookingId(1L)
                .amount(100.0)
                .status(PaymentStatus.PAID)
                .build();
    }

    @Test
    void createOrder_ReturnsCreated() throws Exception {
        when(paymentService.createOrder(any(CreateOrderRequest.class)))
                .thenReturn(createOrderResponse);

        mockMvc.perform(post("/api/v1/payments/create-order")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createOrderRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.paymentId").value(1))
                .andExpect(jsonPath("$.razorpayOrderId").value("order_xyz"));
    }

    @Test
    void verifyPayment_ReturnsOk() throws Exception {
        when(paymentService.verifyAndProcessPayment(any(VerifyPaymentRequest.class)))
                .thenReturn(paymentResponse);

        mockMvc.perform(post("/api/v1/payments/verify")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(verifyPaymentRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("PAID"));
    }

    
}
