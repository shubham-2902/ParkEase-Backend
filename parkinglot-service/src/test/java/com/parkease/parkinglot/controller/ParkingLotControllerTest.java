package com.parkease.parkinglot.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.parkease.parkinglot.dto.request.CreateParkingLotRequest;
import com.parkease.parkinglot.dto.response.ParkingLotResponse;
import com.parkease.parkinglot.enums.LotStatus;
import com.parkease.parkinglot.service.ParkingLotService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ParkingLotController.class)
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("ParkingLotController Unit Tests")
class ParkingLotControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ParkingLotService parkingLotService;

    private ObjectMapper objectMapper;
    private CreateParkingLotRequest createRequest;
    private ParkingLotResponse lotResponse;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        
        createRequest = new CreateParkingLotRequest();
        createRequest.setName("Valid Lot Name");
        createRequest.setAddress("123 Valid St");
        createRequest.setCity("Valid City");
        createRequest.setState("Valid State");
        createRequest.setPincode("560001");
        createRequest.setLatitude(12.34);
        createRequest.setLongitude(56.78);
        createRequest.setTotalSpots(100);
        createRequest.setPricePerHour(50.0);

        lotResponse = ParkingLotResponse.builder()
                .id(1L)
                .name("Test Lot")
                .status(LotStatus.APPROVED)
                .build();
    }

    @Test
    @DisplayName("POST /api/v1/lots — Manager can create lot")
    void createLot_Authorized_ReturnsCreated() throws Exception {
        when(parkingLotService.createLot(any(), anyLong())).thenReturn(lotResponse);

        mockMvc.perform(post("/api/v1/lots")
                .header("X-User-Id", "1")
                .header("X-User-Role", "MANAGER")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("GET /api/v1/lots/nearby — Returns list of lots")
    void getNearbyLots_ReturnsOk() throws Exception {
        when(parkingLotService.getNearbyLots(anyDouble(), anyDouble(), anyDouble())).thenReturn(List.of(lotResponse));

        mockMvc.perform(get("/api/v1/lots/nearby")
                .param("latitude", "12.34")
                .param("longitude", "56.78")
                .param("radiusKm", "10.0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    @DisplayName("PUT /api/v1/lots/{id}/approve — Admin can approve")
    void approveLot_Admin_ReturnsOk() throws Exception {
        when(parkingLotService.approveLot(eq(1L), anyString())).thenReturn(lotResponse);

        mockMvc.perform(put("/api/v1/lots/1/approve")
                .header("X-User-Role", "ADMIN")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("note", "Looks good"))))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("PUT /api/v1/lots/{id}/toggle — Manager can toggle")
    void toggleOpen_Manager_ReturnsOk() throws Exception {
        when(parkingLotService.toggleOpen(anyLong(), anyLong())).thenReturn(lotResponse);

        mockMvc.perform(put("/api/v1/lots/1/toggle")
                .header("X-User-Id", "1"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("GET /api/v1/lots/search — Search returns Ok")
    void searchLots_ReturnsOk() throws Exception {
        when(parkingLotService.searchLots(anyString())).thenReturn(List.of(lotResponse));

        mockMvc.perform(get("/api/v1/lots/search")
                .param("keyword", "Test"))
                .andExpect(status().isOk());
    }
}
