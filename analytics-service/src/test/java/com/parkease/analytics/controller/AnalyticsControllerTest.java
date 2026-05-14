package com.parkease.analytics.controller;

import com.parkease.analytics.dto.response.*;
import com.parkease.analytics.service.AnalyticsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AnalyticsController.class)
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("AnalyticsController Unit Tests")
class AnalyticsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AnalyticsService analyticsService;

    private OccupancyRateResponse occupancyRateResponse;

    @BeforeEach
    void setUp() {
        occupancyRateResponse = OccupancyRateResponse.builder()
                .lotId(1L)
                .occupancyRate(50.0)
                .status("MEDIUM")
                .build();
    }

    @Test
    @DisplayName("GET /occupancy/{id} — Valid role returns OK")
    void getOccupancyRate_Authorized_ReturnsOk() throws Exception {
        when(analyticsService.getOccupancyRate(1L)).thenReturn(occupancyRateResponse);

        mockMvc.perform(get("/api/v1/analytics/occupancy/1")
                .header("X-User-Role", "MANAGER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lotId").value(1));
    }

    @Test
    @DisplayName("GET /occupancy/{id} — Unauthorized role returns Forbidden")
    void getOccupancyRate_Unauthorized_ReturnsForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/occupancy/1")
                .header("X-User-Role", "DRIVER"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /occupancy — Admin role returns OK")
    void getAllOccupancy_Admin_ReturnsOk() throws Exception {
        when(analyticsService.getAllLotsOccupancy()).thenReturn(List.of(occupancyRateResponse));

        mockMvc.perform(get("/api/v1/analytics/occupancy")
                .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].lotId").value(1));
    }

    @Test
    @DisplayName("GET /peak-hours/{id} — Manager role returns OK")
    void getPeakHours_Authorized_ReturnsOk() throws Exception {
        when(analyticsService.getPeakHours(1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/analytics/peak-hours/1")
                .header("X-User-Role", "MANAGER"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("GET /revenue/{id} — Returns revenue report")
    void getRevenue_Authorized_ReturnsOk() throws Exception {
        when(analyticsService.getRevenueByLot(eq(1L), any(), any())).thenReturn(RevenueReportResponse.builder().totalRevenue(100.0).build());

        mockMvc.perform(get("/api/v1/analytics/revenue/1")
                .header("X-User-Role", "MANAGER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRevenue").value(100.0));
    }

    @Test
    @DisplayName("GET /platform — Admin role returns OK")
    void getPlatformSummary_Admin_ReturnsOk() throws Exception {
        when(analyticsService.getPlatformSummary()).thenReturn(PlatformSummaryResponse.builder().totalBookings(10L).build());

        mockMvc.perform(get("/api/v1/analytics/platform")
                .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBookings").value(10));
    }

    @Test
    @DisplayName("GET /daily-report/{id} — Returns report")
    void getDailyReport_Authorized_ReturnsOk() throws Exception {
        when(analyticsService.generateDailyReport(eq(1L), anyString())).thenReturn(DailyReportResponse.builder().date("2023-10-10").build());

        mockMvc.perform(get("/api/v1/analytics/daily-report/1")
                .param("date", "2023-10-10")
                .header("X-User-Role", "MANAGER"))
                .andExpect(status().isOk());
    }
}
