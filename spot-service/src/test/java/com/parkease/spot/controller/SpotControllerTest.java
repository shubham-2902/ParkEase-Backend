package com.parkease.spot.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.parkease.spot.dto.request.BulkCreateSpotRequest;
import com.parkease.spot.dto.request.CreateSpotRequest;
import com.parkease.spot.dto.request.UpdateSpotRequest;
import com.parkease.spot.dto.response.SpotResponse;
import com.parkease.spot.enums.SpotStatus;
import com.parkease.spot.enums.SpotType;
import com.parkease.spot.enums.VehicleType;
import com.parkease.spot.service.SpotService;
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

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = SpotController.class)
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("SpotController Unit Tests")
class SpotControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SpotService spotService;

    private ObjectMapper objectMapper;
    private SpotResponse spotResponse;
    private CreateSpotRequest createRequest;
    private BulkCreateSpotRequest bulkRequest;
    private UpdateSpotRequest updateRequest;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        spotResponse = SpotResponse.builder()
                .id(1L).spotNumber("A1").status(SpotStatus.AVAILABLE).build();

        createRequest = new CreateSpotRequest();
        createRequest.setLotId(1L);
        createRequest.setSpotNumber("A1");
        createRequest.setSpotType(SpotType.STANDARD);
        createRequest.setVehicleType(VehicleType.FOUR_WHEELER);
        createRequest.setPricePerHour(10.0);

        bulkRequest = new BulkCreateSpotRequest();
        bulkRequest.setLotId(1L);
        bulkRequest.setSpotType(SpotType.STANDARD);
        bulkRequest.setVehicleType(VehicleType.FOUR_WHEELER);
        bulkRequest.setPricePerHour(10.0);
        bulkRequest.setSpotPrefix("B-");
        bulkRequest.setStartNumber(1);
        bulkRequest.setCount(10);

        updateRequest = new UpdateSpotRequest();
        updateRequest.setPricePerHour(15.0);
    }

    @Test
    @DisplayName("POST /api/v1/spots — Success")
    void createSpot_ReturnsCreated() throws Exception {
        when(spotService.createSpot(any())).thenReturn(spotResponse);
        mockMvc.perform(post("/api/v1/spots")
                .header("X-User-Role", "MANAGER")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest)))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("POST /api/v1/spots/bulk — Success")
    void bulkCreate_ReturnsCreated() throws Exception {
        when(spotService.createBulkSpots(any())).thenReturn(List.of(spotResponse));
        mockMvc.perform(post("/api/v1/spots/bulk")
                .header("X-User-Role", "MANAGER")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(bulkRequest)))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("GET /api/v1/spots/lot/{lotId} — Returns list")
    void getByLot_ReturnsOk() throws Exception {
        when(spotService.getSpotsByLot(anyLong())).thenReturn(List.of(spotResponse));
        mockMvc.perform(get("/api/v1/spots/lot/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].spotNumber").value("A1"));
    }

    @Test
    @DisplayName("PUT /api/v1/spots/{id}/reserve — Success")
    void reserve_ReturnsOk() throws Exception {
        when(spotService.reserveSpot(anyLong(), anyLong())).thenReturn(spotResponse);
        mockMvc.perform(put("/api/v1/spots/1/reserve")
                .param("bookingId", "100"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("PUT /api/v1/spots/{id} — Success")
    void update_ReturnsOk() throws Exception {
        when(spotService.updateSpot(anyLong(), any())).thenReturn(spotResponse);
        mockMvc.perform(put("/api/v1/spots/1")
                .header("X-User-Role", "MANAGER")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk());
    }
}
