package com.parkease.vehicle.repository;

import com.parkease.vehicle.entity.Vehicle;
import com.parkease.vehicle.enums.VehicleType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    // All active vehicles owned by a driver
    List<Vehicle> findByOwnerIdAndIsActiveTrue(Long ownerId);

    // All vehicles owned by a driver including deactivated
    List<Vehicle> findByOwnerId(Long ownerId);

    // Find by license plate
    Optional<Vehicle> findByLicensePlate(String licensePlate);

    // Find active vehicle by plate
    Optional<Vehicle> findByLicensePlateAndIsActiveTrue(String licensePlate);

    // Find by vehicle type
    List<Vehicle> findByVehicleType(VehicleType vehicleType);

    // Find all EV vehicles
    List<Vehicle> findByIsEVTrue();

    // Find active EV vehicles for a specific owner
    List<Vehicle> findByOwnerIdAndIsEVTrueAndIsActiveTrue(Long ownerId);

    // Check if plate already registered globally
    boolean existsByLicensePlate(String licensePlate);

    // Count active vehicles per owner
    Long countByOwnerIdAndIsActiveTrue(Long ownerId);

    // All active vehicles for admin
    List<Vehicle> findByIsActiveTrue();
}