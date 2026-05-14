package com.parkease.analytics.repository;

import com.parkease.analytics.entity.OccupancyLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OccupancyLogRepository
        extends JpaRepository<OccupancyLog, Long> {

    // Latest occupancy snapshot for a lot
    Optional<OccupancyLog> findTopByLotIdOrderBySnapshotTimeDesc(
            Long lotId);

    // All snapshots for a lot in a time range
    List<OccupancyLog> findByLotIdAndSnapshotTimeBetween(
            Long lotId,
            LocalDateTime from,
            LocalDateTime to);

    // Average occupancy rate for a lot
    @Query("SELECT COALESCE(AVG(o.occupancyRate), 0) " +
           "FROM OccupancyLog o WHERE o.lotId = :lotId")
    Double avgOccupancyRateByLot(@Param("lotId") Long lotId);

    // Hourly average occupancy for a lot (peak hours analysis)
    @Query("SELECT o.hourOfDay, COALESCE(AVG(o.occupancyRate), 0) " +
           "FROM OccupancyLog o " +
           "WHERE o.lotId = :lotId " +
           "GROUP BY o.hourOfDay " +
           "ORDER BY o.hourOfDay ASC")
    List<Object[]> getHourlyAvgOccupancy(@Param("lotId") Long lotId);

    // Peak hours — top 3 busiest hours
    @Query("SELECT o.hourOfDay, COALESCE(AVG(o.occupancyRate), 0) " +
           "AS avgRate FROM OccupancyLog o " +
           "WHERE o.lotId = :lotId " +
           "GROUP BY o.hourOfDay " +
           "ORDER BY avgRate DESC")
    List<Object[]> getPeakHours(@Param("lotId") Long lotId);

    // Count snapshots for a lot today
    @Query("SELECT COUNT(o) FROM OccupancyLog o " +
           "WHERE o.lotId = :lotId " +
           "AND o.snapshotTime >= :startOfDay")
    Long countTodaySnapshots(
            @Param("lotId")      Long lotId,
            @Param("startOfDay") LocalDateTime startOfDay);
}