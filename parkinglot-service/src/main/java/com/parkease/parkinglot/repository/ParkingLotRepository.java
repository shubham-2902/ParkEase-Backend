package com.parkease.parkinglot.repository;

import com.parkease.parkinglot.entity.ParkingLot;
import com.parkease.parkinglot.enums.LotStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ParkingLotRepository extends JpaRepository<ParkingLot, Long> {

    // Find lots by city (case-insensitive) — for drivers searching by city
    List<ParkingLot> findByCityIgnoreCaseAndStatus(
            String city, LotStatus status);

    // Find all lots owned by a manager
    List<ParkingLot> findByManagerId(Long managerId);

    // Find open and approved lots (bookable)
    List<ParkingLot> findByIsOpenTrueAndStatus(LotStatus status);

    // Find lots with available spots
    List<ParkingLot> findByAvailableSpotsGreaterThanAndStatus(
            Integer minSpots, LotStatus status);

    // Find by status for admin dashboard
    List<ParkingLot> findByStatus(LotStatus status);

    // Count lots per city
    Long countByCity(String city);

    // ── Haversine Formula for Geo-Proximity Search ─────────────────
    // Finds lots within a given radius (km) of a GPS coordinate.
    // Formula: 6371 * acos(cos(lat1) * cos(lat2) * cos(lon2-lon1)
    //                      + sin(lat1) * sin(lat2))
    @Query(value = """
        SELECT * FROM parking_lots pl
        WHERE pl.status = 'APPROVED'
          AND pl.is_open = true
          AND (
            6371 * ACOS(
              COS(RADIANS(:latitude))  * COS(RADIANS(pl.latitude))
              * COS(RADIANS(pl.longitude) - RADIANS(:longitude))
              + SIN(RADIANS(:latitude)) * SIN(RADIANS(pl.latitude))
            )
          ) <= :radiusKm
        ORDER BY (
            6371 * ACOS(
              COS(RADIANS(:latitude))  * COS(RADIANS(pl.latitude))
              * COS(RADIANS(pl.longitude) - RADIANS(:longitude))
              + SIN(RADIANS(:latitude)) * SIN(RADIANS(pl.latitude))
            )
        ) ASC
        """,
        nativeQuery = true)
    List<ParkingLot> findNearbyLots(
            @Param("latitude")  double latitude,
            @Param("longitude") double longitude,
            @Param("radiusKm")  double radiusKm);

    // Atomic decrement — called by booking-service when spot is reserved
    @Modifying
    @Query("UPDATE ParkingLot pl SET pl.availableSpots = pl.availableSpots - 1 " +
           "WHERE pl.id = :lotId AND pl.availableSpots > 0")
    int decrementAvailableSpots(@Param("lotId") Long lotId);

    // Atomic increment — called by booking-service on checkout/cancellation
    @Modifying
    @Query("UPDATE ParkingLot pl SET pl.availableSpots = pl.availableSpots + 1 " +
           "WHERE pl.id = :lotId AND pl.availableSpots < pl.totalSpots")
    int incrementAvailableSpots(@Param("lotId") Long lotId);

    // Search by name or address keyword
    @Query("SELECT pl FROM ParkingLot pl WHERE pl.status = 'APPROVED' " +
           "AND (LOWER(pl.name) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "OR LOWER(pl.address) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "OR LOWER(pl.city) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    List<ParkingLot> searchByKeyword(@Param("keyword") String keyword);
}