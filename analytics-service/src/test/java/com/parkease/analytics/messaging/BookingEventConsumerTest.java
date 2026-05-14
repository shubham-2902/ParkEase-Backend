package com.parkease.analytics.messaging;

import com.parkease.analytics.entity.BookingLog;
import com.parkease.analytics.entity.OccupancyLog;
import com.parkease.analytics.repository.BookingLogRepository;
import com.parkease.analytics.repository.OccupancyLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("BookingEventConsumer Unit Tests")
class BookingEventConsumerTest {

    @Mock
    private BookingLogRepository bookingLogRepository;

    @Mock
    private OccupancyLogRepository occupancyLogRepository;

    @InjectMocks
    private BookingEventConsumer bookingEventConsumer;

    private Map<String, Object> eventMap;

    @BeforeEach
    void setUp() {
        eventMap = new HashMap<>();
        eventMap.put("bookingId", 1001);
        eventMap.put("userId", 501);
        eventMap.put("lotId", 1);
        eventMap.put("spotId", 10);
        eventMap.put("vehicleId", 201);
        eventMap.put("vehiclePlate", "KA01AB1234");
        eventMap.put("vehicleType", "FOUR_WHEELER");
        eventMap.put("bookingType", "HOURLY");
        eventMap.put("status", "ACTIVE");
        eventMap.put("totalFare", 150.0);
        eventMap.put("pricePerHour", 50.0);
        eventMap.put("startTime", LocalDateTime.now().toString());
    }

    @Test
    @DisplayName("Should process BOOKING_CREATED event and increment occupancy")
    void handleBookingEvent_Created_IncrementsOccupancy() {
        eventMap.put("eventType", "BOOKING_CREATED");
        
        when(occupancyLogRepository.findTopByLotIdOrderBySnapshotTimeDesc(1L))
                .thenReturn(Optional.empty()); // Initial state

        bookingEventConsumer.handleBookingEvent(eventMap);

        verify(bookingLogRepository, times(1)).save(any(BookingLog.class));
        verify(occupancyLogRepository, times(1)).save(argThat(log -> 
            log.getOccupiedSpots() == 1 && log.getTriggerEvent().equals("BOOKING_CREATED")
        ));
    }

    @Test
    @DisplayName("Should process BOOKING_CHECKED_OUT event and decrement occupancy")
    void handleBookingEvent_CheckedOut_DecrementsOccupancy() {
        eventMap.put("eventType", "BOOKING_CHECKED_OUT");
        eventMap.put("checkInTime", LocalDateTime.now().minusHours(2).toString());
        eventMap.put("checkOutTime", LocalDateTime.now().toString());

        OccupancyLog previous = OccupancyLog.builder()
                .lotId(1L)
                .totalSpots(100)
                .occupiedSpots(10)
                .build();

        when(occupancyLogRepository.findTopByLotIdOrderBySnapshotTimeDesc(1L))
                .thenReturn(Optional.of(previous));

        bookingEventConsumer.handleBookingEvent(eventMap);

        verify(bookingLogRepository, times(1)).save(argThat(log -> 
            log.getDurationMinutes() != null && log.getDurationMinutes() >= 120
        ));
        verify(occupancyLogRepository, times(1)).save(argThat(log -> 
            log.getOccupiedSpots() == 9
        ));
    }

    @Test
    @DisplayName("Should handle parsing errors gracefully without failing consumer")
    void handleBookingEvent_InvalidData_DoesNotThrow() {
        eventMap.put("eventType", "BOOKING_CREATED");
        eventMap.put("totalFare", "INVALID_NUMBER");

        bookingEventConsumer.handleBookingEvent(eventMap);

        verify(bookingLogRepository, never()).save(any());
    }
}
