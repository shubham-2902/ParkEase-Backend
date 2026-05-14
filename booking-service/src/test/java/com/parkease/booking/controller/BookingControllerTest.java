package com.parkease.booking.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.parkease.booking.dto.request.CreateBookingRequest;
import com.parkease.booking.dto.request.ExtendBookingRequest;
import com.parkease.booking.dto.response.BookingResponse;
import com.parkease.booking.enums.BookingStatus;
import com.parkease.booking.enums.BookingType;
import com.parkease.booking.service.BookingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = BookingController.class)
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("BookingController Unit Tests")
class BookingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BookingService bookingService;

    private ObjectMapper objectMapper;
    private BookingResponse bookingResponse;
    private CreateBookingRequest createRequest;
    private ExtendBookingRequest extendRequest;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        
        bookingResponse = BookingResponse.builder()
                .id(1L).userId(1L).status(BookingStatus.RESERVED).build();

        createRequest = new CreateBookingRequest();
        createRequest.setVehicleId(1L);
        createRequest.setLotId(1L);
        createRequest.setSpotId(1L);
        createRequest.setBookingType(BookingType.PRE_BOOKING);
        createRequest.setStartTime(LocalDateTime.now().plusHours(1));
        createRequest.setEndTime(LocalDateTime.now().plusHours(3));

        extendRequest = new ExtendBookingRequest();
        extendRequest.setNewEndTime(LocalDateTime.now().plusHours(4));
    }

    @Test
    @DisplayName("POST /api/v1/bookings — Success")
    void createBooking_ReturnsCreated() throws Exception {
        when(bookingService.createBooking(any(), anyLong())).thenReturn(bookingResponse);
        mockMvc.perform(post("/api/v1/bookings")
                .header("X-User-Id", "1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("PUT /api/v1/bookings/{id}/extend — Success")
    void extendBooking_ReturnsOk() throws Exception {
        when(bookingService.extendBooking(anyLong(), any(), anyLong())).thenReturn(bookingResponse);
        mockMvc.perform(put("/api/v1/bookings/1/extend")
                .header("X-User-Id", "1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(extendRequest)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("GET /api/v1/bookings/my/history — Success")
    void getHistory_ReturnsOk() throws Exception {
        when(bookingService.getBookingHistory(anyLong())).thenReturn(List.of(bookingResponse));
        mockMvc.perform(get("/api/v1/bookings/my/history")
                .header("X-User-Id", "1"))
                .andExpect(status().isOk());
    }
}
