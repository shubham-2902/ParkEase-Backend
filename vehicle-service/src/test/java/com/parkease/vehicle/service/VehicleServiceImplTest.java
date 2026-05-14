package com.parkease.vehicle.service;

import com.parkease.vehicle.dto.response.VehicleResponse;
import com.parkease.vehicle.entity.Vehicle;
import com.parkease.vehicle.enums.VehicleType;
import com.parkease.vehicle.exception.DuplicateLicensePlateException;
import com.parkease.vehicle.exception.UnauthorizedVehicleAccessException;
import com.parkease.vehicle.exception.VehicleNotFoundException;
import com.parkease.vehicle.repository.VehicleRepository;
import com.parkease.vehicle.service.impl.VehicleServiceImpl;
import com.parkease.vehicle.support.VehicleTestData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VehicleServiceImplTest {

    @Mock
    private VehicleRepository vehicleRepository;

    @InjectMocks
    private VehicleServiceImpl vehicleService;

    @Test
    void registerVehicleNormalizesPlateAndPersistsActiveVehicle() {
        when(vehicleRepository.existsByLicensePlate(VehicleTestData.LICENSE_PLATE)).thenReturn(false);
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(invocation -> {
            Vehicle vehicle = invocation.getArgument(0);
            vehicle.setId(1L);
            return vehicle;
        });

        VehicleResponse response = vehicleService.registerVehicle(
                VehicleTestData.registerRequest(), VehicleTestData.OWNER_ID);

        assertThat(response.getLicensePlate()).isEqualTo(VehicleTestData.LICENSE_PLATE);
        assertThat(response.getOwnerId()).isEqualTo(VehicleTestData.OWNER_ID);
        assertThat(response.getIsActive()).isTrue();
        assertThat(response.getIsEV()).isTrue();
        verify(vehicleRepository).existsByLicensePlate(VehicleTestData.LICENSE_PLATE);
    }

    @Test
    void registerVehicleRejectsDuplicatePlate() {
        when(vehicleRepository.existsByLicensePlate(VehicleTestData.LICENSE_PLATE)).thenReturn(true);

        assertThatThrownBy(() -> vehicleService.registerVehicle(
                VehicleTestData.registerRequest(), VehicleTestData.OWNER_ID))
                .isInstanceOf(DuplicateLicensePlateException.class)
                .hasMessageContaining(VehicleTestData.LICENSE_PLATE);

        verify(vehicleRepository, never()).save(any());
    }

    @Test
    void getVehicleByIdReturnsOwnedVehicle() {
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(VehicleTestData.vehicle()));

        VehicleResponse response = vehicleService.getVehicleById(1L, VehicleTestData.OWNER_ID);

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getLicensePlate()).isEqualTo(VehicleTestData.LICENSE_PLATE);
    }

    @Test
    void getVehicleByIdRejectsOtherOwner() {
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(VehicleTestData.vehicle()));

        assertThatThrownBy(() -> vehicleService.getVehicleById(1L, VehicleTestData.OTHER_OWNER_ID))
                .isInstanceOf(UnauthorizedVehicleAccessException.class);
    }

    @Test
    void getVehicleByPlateFindsActiveVehicleWithNormalizedPlate() {
        when(vehicleRepository.findByLicensePlateAndIsActiveTrue(VehicleTestData.LICENSE_PLATE))
                .thenReturn(Optional.of(VehicleTestData.vehicle()));

        VehicleResponse response = vehicleService.getVehicleByPlate(" ka01ab1234 ", VehicleTestData.OWNER_ID);

        assertThat(response.getLicensePlate()).isEqualTo(VehicleTestData.LICENSE_PLATE);
    }

    @Test
    void getVehicleByPlateThrowsWhenVehicleMissing() {
        when(vehicleRepository.findByLicensePlateAndIsActiveTrue(VehicleTestData.LICENSE_PLATE))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> vehicleService.getVehicleByPlate(" ka01ab1234 ", VehicleTestData.OWNER_ID))
                .isInstanceOf(VehicleNotFoundException.class);
    }

    @Test
    void updateVehicleAppliesOnlyProvidedValues() {
        Vehicle vehicle = VehicleTestData.vehicle();
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        when(vehicleRepository.save(vehicle)).thenReturn(vehicle);

        VehicleResponse response = vehicleService.updateVehicle(
                1L, VehicleTestData.updateRequest(), VehicleTestData.OWNER_ID);

        assertThat(response.getMake()).isEqualTo("Tata");
        assertThat(response.getModel()).isEqualTo("Nexon EV");
        assertThat(response.getIsEV()).isTrue();
        verify(vehicleRepository).save(vehicle);
    }

    @Test
    void deleteVehicleSoftDeletesOwnedVehicle() {
        Vehicle vehicle = VehicleTestData.vehicle();
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));

        vehicleService.deleteVehicle(1L, VehicleTestData.OWNER_ID);

        assertThat(vehicle.getIsActive()).isFalse();
        verify(vehicleRepository).save(vehicle);
    }

    @Test
    void markAsEVUpdatesFlag() {
        Vehicle vehicle = VehicleTestData.vehicle();
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        when(vehicleRepository.save(vehicle)).thenReturn(vehicle);

        VehicleResponse response = vehicleService.markAsEV(1L, VehicleTestData.OWNER_ID);

        assertThat(response.getIsEV()).isTrue();
    }

    @Test
    void delegatesReadQueriesToRepository() {
        Vehicle vehicle = VehicleTestData.vehicle();
        when(vehicleRepository.findByOwnerId(VehicleTestData.OWNER_ID)).thenReturn(List.of(vehicle));
        when(vehicleRepository.findByOwnerIdAndIsActiveTrue(VehicleTestData.OWNER_ID)).thenReturn(List.of(vehicle));
        when(vehicleRepository.findAll()).thenReturn(List.of(vehicle));
        when(vehicleRepository.findByVehicleType(VehicleType.FOUR_WHEELER)).thenReturn(List.of(vehicle));
        when(vehicleRepository.findByIsEVTrue()).thenReturn(List.of(vehicle));
        when(vehicleRepository.countByOwnerIdAndIsActiveTrue(VehicleTestData.OWNER_ID)).thenReturn(1L);
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));

        assertThat(vehicleService.getVehiclesByOwner(VehicleTestData.OWNER_ID)).hasSize(1);
        assertThat(vehicleService.getActiveVehiclesByOwner(VehicleTestData.OWNER_ID)).hasSize(1);
        assertThat(vehicleService.getAllVehicles()).hasSize(1);
        assertThat(vehicleService.getVehiclesByType(VehicleType.FOUR_WHEELER)).hasSize(1);
        assertThat(vehicleService.getAllEVVehicles()).hasSize(1);
        assertThat(vehicleService.countVehiclesByOwner(VehicleTestData.OWNER_ID)).isOne();
        assertThat(vehicleService.getVehicleType(1L)).isEqualTo("FOUR_WHEELER");
        assertThat(vehicleService.isEVVehicle(1L)).isFalse();
    }
}
