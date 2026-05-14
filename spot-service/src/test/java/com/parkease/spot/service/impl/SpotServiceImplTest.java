package com.parkease.spot.service.impl;

import com.parkease.spot.dto.request.BulkCreateSpotRequest;
import com.parkease.spot.dto.request.CreateSpotRequest;
import com.parkease.spot.dto.request.UpdateSpotRequest;
import com.parkease.spot.dto.response.SpotResponse;
import com.parkease.spot.entity.ParkingSpot;
import com.parkease.spot.enums.SpotStatus;
import com.parkease.spot.enums.SpotType;
import com.parkease.spot.enums.VehicleType;
import com.parkease.spot.exception.SpotNotAvailableException;
import com.parkease.spot.exception.SpotNotFoundException;
import com.parkease.spot.repository.SpotRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("SpotServiceImpl Unit Tests")
class SpotServiceImplTest {

    @Mock private SpotRepository spotRepository;

    @InjectMocks
    private SpotServiceImpl spotService;

    private CreateSpotRequest createRequest;
    private ParkingSpot spot;

    @BeforeEach
    void setUp() {
        createRequest = new CreateSpotRequest();
        createRequest.setLotId(1L);
        createRequest.setSpotNumber("A1");
        createRequest.setFloor(1);
        createRequest.setSpotType(SpotType.STANDARD);
        createRequest.setVehicleType(VehicleType.FOUR_WHEELER);
        createRequest.setPricePerHour(10.0);

        spot = ParkingSpot.builder()
                .id(1L).lotId(1L).spotNumber("A1").floor(1)
                .spotType(SpotType.STANDARD).vehicleType(VehicleType.FOUR_WHEELER)
                .pricePerHour(10.0).status(SpotStatus.AVAILABLE)
                .build();
    }

    @Test
    void createSpot_Success() {
        when(spotRepository.existsByLotIdAndSpotNumber(1L, "A1")).thenReturn(false);
        when(spotRepository.save(any(ParkingSpot.class))).thenReturn(spot);

        SpotResponse response = spotService.createSpot(createRequest);

        assertThat(response.getSpotNumber()).isEqualTo("A1");
    }

    @Test
    void createBulkSpots_Success() {
        BulkCreateSpotRequest bulk = new BulkCreateSpotRequest();
        bulk.setLotId(1L);
        bulk.setSpotPrefix("B");
        bulk.setStartNumber(1);
        bulk.setCount(5);
        bulk.setFloor(1);
        bulk.setSpotType(SpotType.STANDARD);
        bulk.setVehicleType(VehicleType.FOUR_WHEELER);
        bulk.setPricePerHour(10.0);

        when(spotRepository.existsByLotIdAndSpotNumber(anyLong(), anyString())).thenReturn(false);
        when(spotRepository.saveAll(any())).thenReturn(Collections.singletonList(spot));

        List<SpotResponse> results = spotService.createBulkSpots(bulk);
        assertThat(results).isNotEmpty();
    }

    @Test
    void updateSpot_Success() {
        UpdateSpotRequest update = new UpdateSpotRequest();
        update.setPricePerHour(15.0);
        
        when(spotRepository.findById(1L)).thenReturn(Optional.of(spot));
        when(spotRepository.save(any())).thenReturn(spot);

        spotService.updateSpot(1L, update);
        assertThat(spot.getPricePerHour()).isEqualTo(15.0);
    }

    @Test
    void getSpotsByLot_ReturnsList() {
        when(spotRepository.findByLotId(1L)).thenReturn(List.of(spot));
        List<SpotResponse> results = spotService.getSpotsByLot(1L);
        assertThat(results).hasSize(1);
    }

    @Test
    void reserveSpot_Success() {
        when(spotRepository.findById(1L)).thenReturn(Optional.of(spot));
        when(spotRepository.transitionStatus(eq(1L), any(), eq(SpotStatus.RESERVED), anyLong())).thenReturn(1);

        SpotResponse response = spotService.reserveSpot(1L, 100L);
        assertThat(response).isNotNull();
    }

    @Test
    void releaseSpot_Success() {
        when(spotRepository.findById(1L)).thenReturn(Optional.of(spot));
        when(spotRepository.releaseSpot(1L)).thenReturn(1);

        SpotResponse response = spotService.releaseSpot(1L);
        assertThat(response).isNotNull();
    }

    @Test
    void deleteSpot_ThrowsExceptionIfOccupied() {
        spot.setStatus(SpotStatus.OCCUPIED);
        when(spotRepository.findById(1L)).thenReturn(Optional.of(spot));
        assertThrows(SpotNotAvailableException.class, () -> spotService.deleteSpot(1L));
    }
}
