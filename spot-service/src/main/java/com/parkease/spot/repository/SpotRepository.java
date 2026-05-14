package com.parkease.spot.repository;

import com.parkease.spot.entity.ParkingSpot;
import com.parkease.spot.enums.SpotStatus;
import com.parkease.spot.enums.SpotType;
import com.parkease.spot.enums.VehicleType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SpotRepository extends JpaRepository<ParkingSpot, Long> {

    // All spots in a lot
    List<ParkingSpot> findByLotId(Long lotId);

    // Spots filtered by status in a lot
    List<ParkingSpot> findByLotIdAndStatus(Long lotId, SpotStatus status);

    // Spots filtered by type in a lot
    List<ParkingSpot> findByLotIdAndSpotType(Long lotId, SpotType spotType);

    // Spots filtered by vehicle type in a lot
    List<ParkingSpot> findByLotIdAndVehicleType(Long lotId, VehicleType vehicleType);

    // Available spots of a specific type in a lot
    List<ParkingSpot> findByLotIdAndSpotTypeAndStatus(
            Long lotId, SpotType spotType, SpotStatus status);

    // Available spots for a specific vehicle type in a lot
    List<ParkingSpot> findByLotIdAndVehicleTypeAndStatus(
            Long lotId, VehicleType vehicleType, SpotStatus status);

    // EV charging spots in a lot
    List<ParkingSpot> findByLotIdAndIsEVChargingTrue(Long lotId);

    // Available EV charging spots
    List<ParkingSpot> findByLotIdAndIsEVChargingTrueAndStatus(
            Long lotId, SpotStatus status);

    // Handicapped spots
    List<ParkingSpot> findByLotIdAndIsHandicappedTrue(Long lotId);

    // Count spots by status in a lot
    Long countByLotIdAndStatus(Long lotId, SpotStatus status);

    // Count total spots in a lot
    Long countByLotId(Long lotId);

    // Find spot currently linked to a booking
    Optional<ParkingSpot> findByCurrentBookingId(Long bookingId);

    // Check if spot number already exists in a lot
    boolean existsByLotIdAndSpotNumber(Long lotId, String spotNumber);

    // Atomic status transition — used by booking-service
    // Only transitions if current status matches one of the expected statuses
    @Modifying
    @Query("UPDATE ParkingSpot ps SET ps.status = :newStatus, " +
           "ps.currentBookingId = :bookingId " +
           "WHERE ps.id = :spotId AND ps.status IN :expectedStatuses")
    int transitionStatus(
            @Param("spotId")           Long spotId,
            @Param("expectedStatuses") List<SpotStatus> expectedStatuses,
            @Param("newStatus")        SpotStatus newStatus,
            @Param("bookingId")        Long bookingId);

    // Release spot — clear booking reference
    @Modifying
    @Query("UPDATE ParkingSpot ps SET ps.status = 'AVAILABLE', " +
           "ps.currentBookingId = NULL " +
           "WHERE ps.id = :spotId")
    int releaseSpot(@Param("spotId") Long spotId);

    // Find all spots on a specific floor in a lot
    List<ParkingSpot> findByLotIdAndFloor(Long lotId, Integer floor);

    // Spots filtered by multiple criteria
    @Query("SELECT ps FROM ParkingSpot ps " +
           "WHERE ps.lotId = :lotId " +
           "AND (:status IS NULL OR ps.status = :status) " +
           "AND (:spotType IS NULL OR ps.spotType = :spotType) " +
           "AND (:vehicleType IS NULL OR ps.vehicleType = :vehicleType) " +
           "AND (:isEV IS NULL OR ps.isEVCharging = :isEV) " +
           "AND (:isHandicapped IS NULL OR ps.isHandicapped = :isHandicapped)")
    List<ParkingSpot> findByFilters(
            @Param("lotId")         Long lotId,
            @Param("status")        SpotStatus status,
            @Param("spotType")      SpotType spotType,
            @Param("vehicleType")   VehicleType vehicleType,
            @Param("isEV")          Boolean isEV,
            @Param("isHandicapped") Boolean isHandicapped);
}