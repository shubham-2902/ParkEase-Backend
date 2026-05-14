package com.parkease.analytics.service.impl;

import com.parkease.analytics.dto.response.*;
import com.parkease.analytics.entity.OccupancyLog;
import com.parkease.analytics.exception.AnalyticsDataNotFoundException;
import com.parkease.analytics.exception.InvalidDateRangeException;
import com.parkease.analytics.exception.InvalidLotException;
import com.parkease.analytics.repository.BookingLogRepository;
import com.parkease.analytics.repository.OccupancyLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AnalyticsServiceImpl Unit Tests")
class AnalyticsServiceImplTest {

    @Mock
    private BookingLogRepository bookingLogRepository;

    @Mock
    private OccupancyLogRepository occupancyLogRepository;

    @InjectMocks
    private AnalyticsServiceImpl analyticsService;

    private OccupancyLog occupancyLog;

    @BeforeEach
    void setUp() {
        occupancyLog = OccupancyLog.builder()
                .id(1L)
                .lotId(1L)
                .totalSpots(100)
                .occupiedSpots(60)
                .availableSpots(40)
                .occupancyRate(60.0)
                .snapshotTime(LocalDateTime.now())
                .build();
    }

    @Nested
    @DisplayName("Occupancy Tests")
    class OccupancyTests {
        @Test
        void getOccupancyRate_ValidLotId_ReturnsResponse() {
            when(occupancyLogRepository.findTopByLotIdOrderBySnapshotTimeDesc(1L))
                    .thenReturn(Optional.of(occupancyLog));

            OccupancyRateResponse response = analyticsService.getOccupancyRate(1L);

            assertThat(response).isNotNull();
            assertThat(response.getOccupancyRate()).isEqualTo(60.0);
            assertThat(response.getStatus()).isEqualTo("MEDIUM");
        }

        @Test
        void getOccupancyRate_InvalidLotId_ThrowsException() {
            assertThrows(InvalidLotException.class, () -> analyticsService.getOccupancyRate(-1L));
        }

        @Test
        void getOccupancyRate_NoData_ThrowsException() {
            when(occupancyLogRepository.findTopByLotIdOrderBySnapshotTimeDesc(2L))
                    .thenReturn(Optional.empty());

            assertThrows(AnalyticsDataNotFoundException.class, () -> analyticsService.getOccupancyRate(2L));
        }

        @Test
        void getAllLotsOccupancy_ReturnsList() {
            when(occupancyLogRepository.findAll()).thenReturn(List.of(occupancyLog));
            when(occupancyLogRepository.findTopByLotIdOrderBySnapshotTimeDesc(1L)).thenReturn(Optional.of(occupancyLog));

            List<OccupancyRateResponse> responses = analyticsService.getAllLotsOccupancy();

            assertThat(responses).hasSize(1);
            assertThat(responses.get(0).getLotId()).isEqualTo(1L);
        }
    }

    @Nested
    @DisplayName("Peak Hour & Breakdown Tests")
    class PeakHourTests {
        @Test
        @DisplayName("getPeakHours — Returns top hours")
        void getPeakHours_ReturnsTopHours() {
            List<Object[]> results = new java.util.ArrayList<>();
            results.add(new Object[]{14, 85.0});
            when(occupancyLogRepository.getPeakHours(1L)).thenReturn(results);

            List<PeakHourResponse> response = analyticsService.getPeakHours(1L);

            assertThat(response).hasSize(1);
            assertThat(response.get(0).getHour()).isEqualTo(14);
            assertThat(response.get(0).getCategory()).isEqualTo("HIGH");
        }

        @Test
        void getPeakHours_NoData_ThrowsException() {
            when(occupancyLogRepository.getPeakHours(1L)).thenReturn(Collections.emptyList());
            assertThrows(AnalyticsDataNotFoundException.class, () -> analyticsService.getPeakHours(1L));
        }

        @Test
        @DisplayName("getHourlyBreakdown — Returns full list")
        void getHourlyBreakdown_ReturnsFullList() {
            List<Object[]> results = new java.util.ArrayList<>();
            results.add(new Object[]{10, 50.0});
            when(occupancyLogRepository.getHourlyAvgOccupancy(1L)).thenReturn(results);

            List<PeakHourResponse> response = analyticsService.getHourlyBreakdown(1L);

            assertThat(response).hasSize(1);
            assertThat(response.get(0).getHourLabel()).isEqualTo("10:00 - 11:00");
        }
    }

    @Nested
    @DisplayName("Revenue & Report Tests")
    class RevenueTests {
        @Test
        void getRevenueByLot_ValidRange_ReturnsReport() {
            LocalDateTime from = LocalDateTime.now().minusDays(7);
            LocalDateTime to = LocalDateTime.now();

            when(bookingLogRepository.sumRevenueByLotAndDateRange(eq(1L), any(), any())).thenReturn(5000.0);
            when(bookingLogRepository.countByLotIdAndEventType(1L, "BOOKING_CHECKED_OUT")).thenReturn(100L);
            when(bookingLogRepository.getDailyRevenue(eq(1L), any(), any())).thenReturn(Collections.emptyList());

            RevenueReportResponse response = analyticsService.getRevenueByLot(1L, from, to);

            assertThat(response.getTotalRevenue()).isEqualTo(5000.0);
            assertThat(response.getAverageFare()).isEqualTo(50.0);
        }

        @Test
        void getRevenueByLot_InvalidRange_ThrowsException() {
            LocalDateTime from = LocalDateTime.now();
            LocalDateTime to = LocalDateTime.now().minusDays(1);

            assertThrows(InvalidDateRangeException.class, () -> analyticsService.getRevenueByLot(1L, from, to));
        }

        @Test
        void getRevenueByLot_RangeTooLarge_ThrowsException() {
            LocalDateTime from = LocalDateTime.now().minusDays(400);
            LocalDateTime to = LocalDateTime.now();

            assertThrows(InvalidDateRangeException.class, () -> analyticsService.getRevenueByLot(1L, from, to));
        }

        @Test
        void generateDailyReport_ValidDate_ReturnsReport() {
            when(bookingLogRepository.countByLotIdAndEventType(anyLong(), anyString())).thenReturn(50L);
            when(occupancyLogRepository.findTopByLotIdOrderBySnapshotTimeDesc(1L)).thenReturn(Optional.of(occupancyLog));
            when(bookingLogRepository.avgDurationByLot(1L)).thenReturn(120.0);

            DailyReportResponse response = analyticsService.generateDailyReport(1L, "2023-10-10");

            assertThat(response.getDate()).isEqualTo("2023-10-10");
            assertThat(response.getTotalRevenue()).isZero(); // null from repo defaults to 0
        }
    }

    @Nested
    @DisplayName("Platform Summary Tests")
    class PlatformTests {
        @Test
        void getPlatformSummary_ReturnsAggregateData() {
            when(bookingLogRepository.countByEventType(anyString())).thenReturn(100L);
            when(bookingLogRepository.sumPlatformRevenue()).thenReturn(10000.0);
            when(bookingLogRepository.getMostBookedLots()).thenReturn(Collections.emptyList());
            when(bookingLogRepository.getVehicleTypeBreakdown()).thenReturn(Collections.emptyList());

            PlatformSummaryResponse response = analyticsService.getPlatformSummary();

            assertThat(response.getTotalBookings()).isEqualTo(100L);
            assertThat(response.getTotalRevenue()).isEqualTo(10000.0);
        }
    }

    @Test
    @DisplayName("getSpotTypeUtilisation — Returns stats")
    void getSpotTypeUtilisation_ReturnsStats() {
        List<Object[]> results = new java.util.ArrayList<>();
        results.add(new Object[]{"COMPACT", 10L});
        when(bookingLogRepository.getSpotTypeUtilisation(1L)).thenReturn(results);

        List<SpotTypeUtilisationResponse> response = analyticsService.getSpotTypeUtilisation(1L);

        assertThat(response).hasSize(1);
        assertThat(response.get(0).getSpotType()).isEqualTo("COMPACT");
        assertThat(response.get(0).getUtilisationPercent()).isEqualTo(100.0);
    }
}
