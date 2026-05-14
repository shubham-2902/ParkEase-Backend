package com.parkease.vehicle.support;

import com.parkease.vehicle.dto.request.RegisterVehicleRequest;
import com.parkease.vehicle.dto.request.UpdateVehicleRequest;
import com.parkease.vehicle.dto.response.VehicleResponse;
import com.parkease.vehicle.entity.Vehicle;
import com.parkease.vehicle.enums.VehicleType;

import java.time.LocalDate;
import java.time.LocalDateTime;


// Pre-filled Form Template for testing the controller
public final class VehicleTestData {

    public static final long OWNER_ID = 42L;
    public static final long OTHER_OWNER_ID = 99L;
    public static final String LICENSE_PLATE = "KA01AB1234";

    private VehicleTestData() {
    }

    public static RegisterVehicleRequest registerRequest() {
        RegisterVehicleRequest request = new RegisterVehicleRequest();
        request.setLicensePlate(" ka01ab1234 ");
        request.setMake("Hyundai");
        request.setModel("Ioniq 5");
        request.setColor("White");
        request.setYear(2025);
        request.setVehicleType(VehicleType.FOUR_WHEELER);
        request.setIsEV(true);
        request.setRegistrationExpiry(LocalDate.now().plusYears(10));
        request.setInsuranceNumber("INS-123");
        request.setInsuranceExpiry(LocalDate.now().plusYears(1));
        return request;
    }

    public static RegisterVehicleRequest validControllerRequest() {
        RegisterVehicleRequest request = registerRequest();
        request.setLicensePlate(LICENSE_PLATE);
        return request;
    }

    public static UpdateVehicleRequest updateRequest() {
        UpdateVehicleRequest request = new UpdateVehicleRequest();
        request.setMake("Tata");
        request.setModel("Nexon EV");
        request.setColor("Blue");
        request.setYear(2024);
        request.setVehicleType(VehicleType.FOUR_WHEELER);
        request.setIsEV(true);
        request.setInsuranceNumber("INS-456");
        return request;
    }

    public static Vehicle vehicle() {
        return Vehicle.builder()
                .id(1L)
                .ownerId(OWNER_ID)
                .licensePlate(LICENSE_PLATE)
                .make("Hyundai")
                .model("Ioniq 5")
                .color("White")
                .year(2025)
                .vehicleType(VehicleType.FOUR_WHEELER)
                .isEV(false)
                .isActive(true)
                .registrationExpiry(LocalDate.now().plusYears(10))
                .insuranceNumber("INS-123")
                .insuranceExpiry(LocalDate.now().plusYears(1))
                .createdAt(LocalDateTime.now().minusDays(1))
                .updatedAt(LocalDateTime.now())
                .build();
    }

    public static VehicleResponse response() {
        Vehicle vehicle = vehicle();
        return VehicleResponse.builder()
                .id(vehicle.getId())
                .ownerId(vehicle.getOwnerId())
                .licensePlate(vehicle.getLicensePlate())
                .make(vehicle.getMake())
                .model(vehicle.getModel())
                .color(vehicle.getColor())
                .year(vehicle.getYear())
                .vehicleType(vehicle.getVehicleType())
                .isEV(vehicle.getIsEV())
                .isActive(vehicle.getIsActive())
                .registrationExpiry(vehicle.getRegistrationExpiry())
                .insuranceNumber(vehicle.getInsuranceNumber())
                .insuranceExpiry(vehicle.getInsuranceExpiry())
                .createdAt(vehicle.getCreatedAt())
                .updatedAt(vehicle.getUpdatedAt())
                .build();
    }
}
