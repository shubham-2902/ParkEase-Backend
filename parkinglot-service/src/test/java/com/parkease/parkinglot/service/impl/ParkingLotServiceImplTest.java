package com.parkease.parkinglot.service.impl;

import com.parkease.parkinglot.dto.request.CreateParkingLotRequest;
import com.parkease.parkinglot.dto.request.UpdateParkingLotRequest;
import com.parkease.parkinglot.dto.response.ParkingLotResponse;
import com.parkease.parkinglot.entity.ParkingLot;
import com.parkease.parkinglot.enums.LotStatus;
import com.parkease.parkinglot.exception.ParkingLotNotApprovedException;
import com.parkease.parkinglot.exception.UnauthorizedAccessException;
import com.parkease.parkinglot.repository.ParkingLotRepository;
import com.parkease.parkinglot.util.HaversineUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;


import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ParkingLotServiceImpl Unit Tests")
class ParkingLotServiceImplTest {

    @Mock private ParkingLotRepository lotRepository;
    @Mock private HaversineUtil haversineUtil;

    @InjectMocks
    private ParkingLotServiceImpl parkingLotService;

    private CreateParkingLotRequest createRequest;
    private ParkingLot lot;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(parkingLotService, "defaultRadiusKm", 10.0);

        createRequest = new CreateParkingLotRequest();
        createRequest.setName("Test Lot");
        createRequest.setLatitude(12.34);
        createRequest.setLongitude(56.78);
        createRequest.setTotalSpots(100);

        lot = ParkingLot.builder()
                .id(1L)
                .name("Test Lot")
                .managerId(1L)
                .latitude(12.34)
                .longitude(56.78)
                .totalSpots(100)
                .availableSpots(100)
                .status(LotStatus.PENDING)
                .isOpen(true)
                .build();
    }

    @Test
    @DisplayName("Create Lot - Valid Coordinates")
    void createLot_ValidRequest_CreatesLot() {
        when(haversineUtil.isValidCoordinate(12.34, 56.78)).thenReturn(true);
        when(lotRepository.save(any(ParkingLot.class))).thenReturn(lot);

        ParkingLotResponse response = parkingLotService.createLot(createRequest, 1L);

        assertThat(response).isNotNull();
        assertThat(response.getStatus()).isEqualTo(LotStatus.PENDING);
    }

    @Test
    @DisplayName("Create Lot - Invalid GPS Throws Exception")
    void createLot_InvalidGps_ThrowsException() {
        when(haversineUtil.isValidCoordinate(anyDouble(), anyDouble())).thenReturn(false);
        assertThrows(IllegalArgumentException.class, () -> parkingLotService.createLot(createRequest, 1L));
    }

    @Test
    @DisplayName("Update Lot - Adjust Spot Capacity")
    void updateLot_AdjustCapacity_Success() {
        UpdateParkingLotRequest update = new UpdateParkingLotRequest();
        update.setTotalSpots(150); // Add 50 spots
        
        when(lotRepository.findById(1L)).thenReturn(Optional.of(lot));
        when(lotRepository.save(any(ParkingLot.class))).thenReturn(lot);

        ParkingLotResponse response = parkingLotService.updateLot(1L, update, 1L);

        assertThat(response.getTotalSpots()).isEqualTo(150);
        assertThat(response.getAvailableSpots()).isEqualTo(150);
    }

    @Test
    @DisplayName("Update Lot - Ownership Check Fail")
    void updateLot_Unauthorized_ThrowsException() {
        when(lotRepository.findById(1L)).thenReturn(Optional.of(lot));
        assertThrows(UnauthorizedAccessException.class, () -> parkingLotService.updateLot(1L, null, 2L));
    }

    @Test
    @DisplayName("Toggle Open - Must Be Approved")
    void toggleOpen_NotApproved_ThrowsException() {
        when(lotRepository.findById(1L)).thenReturn(Optional.of(lot));
        assertThrows(ParkingLotNotApprovedException.class, () -> parkingLotService.toggleOpen(1L, 1L));
    }

    @Test
    @DisplayName("Toggle Open - Success when Approved")
    void toggleOpen_Success() {
        lot.setStatus(LotStatus.APPROVED);
        when(lotRepository.findById(1L)).thenReturn(Optional.of(lot));
        when(lotRepository.save(any())).thenReturn(lot);

        ParkingLotResponse response = parkingLotService.toggleOpen(1L, 1L);
        assertThat(response.getIsOpen()).isFalse(); // Toggled from true to false
    }

    @Test
    @DisplayName("Nearby Search - Radius Logic")
    void getNearbyLots_RadiusCheck() {
        lot.setStatus(LotStatus.APPROVED);
        when(haversineUtil.isValidCoordinate(anyDouble(), anyDouble())).thenReturn(true);
        when(lotRepository.findNearbyLots(12.0, 56.0, 5.0)).thenReturn(List.of(lot));
        when(haversineUtil.calculateDistance(anyDouble(), anyDouble(), anyDouble(), anyDouble())).thenReturn(2.5);

        List<ParkingLotResponse> results = parkingLotService.getNearbyLots(12.0, 56.0, 5.0);
        assertThat(results).hasSize(1);
    }

    @Test
    @DisplayName("Admin Reject Lot")
    void rejectLot_SetsRejected() {
        when(lotRepository.findById(1L)).thenReturn(Optional.of(lot));
        when(lotRepository.save(any())).thenReturn(lot);

        ParkingLotResponse response = parkingLotService.rejectLot(1L, "Invalid Location");
        assertThat(response.getStatus()).isEqualTo(LotStatus.REJECTED);
        assertThat(response.getIsOpen()).isFalse();
    }

    @Test
    @DisplayName("Internal: Decrement Spots Failure")
    void decrementSpots_ZeroAvailable_ThrowsException() {
        when(lotRepository.decrementAvailableSpots(1L)).thenReturn(0);
        assertThrows(IllegalStateException.class, () -> parkingLotService.decrementAvailableSpots(1L));
    }

    @Test
    @DisplayName("Internal: Increment Spots Success")
    void incrementSpots_Success() {
        when(lotRepository.incrementAvailableSpots(1L)).thenReturn(1);
        assertDoesNotThrow(() -> parkingLotService.incrementAvailableSpots(1L));
        verify(lotRepository).incrementAvailableSpots(1L);
    }
}
