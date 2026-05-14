package com.parkease.payment.repository;

import com.parkease.payment.entity.Payment;
import com.parkease.payment.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByBookingId(Long bookingId);

    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);

    Optional<Payment> findByRazorpayPaymentId(String razorpayPaymentId);

    List<Payment> findByUserId(Long userId);

    List<Payment> findByStatus(PaymentStatus status);

    List<Payment> findByLotId(Long lotId);

    List<Payment> findByPaidAtBetween(
            LocalDateTime from, LocalDateTime to);

    List<Payment> findByLotIdAndPaidAtBetween(
            Long lotId, LocalDateTime from, LocalDateTime to);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p " +
           "WHERE p.lotId = :lotId AND p.status = 'PAID'")
    Double sumRevenueByLotId(@Param("lotId") Long lotId);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p " +
           "WHERE p.lotId = :lotId AND p.status = 'PAID' " +
           "AND p.paidAt BETWEEN :from AND :to")
    Double sumRevenueByLotIdAndDateRange(
            @Param("lotId") Long lotId,
            @Param("from")  LocalDateTime from,
            @Param("to")    LocalDateTime to);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p " +
           "WHERE p.status = 'PAID'")
    Double sumTotalRevenue();

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p " +
           "WHERE p.status = 'PAID' AND p.paidAt BETWEEN :from AND :to")
    Double sumTotalRevenueByDateRange(
            @Param("from") LocalDateTime from,
            @Param("to")   LocalDateTime to);

    Long countByUserId(Long userId);

    @Query(value = "SELECT DATE(p.paid_at) as payDate, " +
                   "SUM(p.amount) as dailyRevenue " +
                   "FROM payments p " +
                   "WHERE p.lot_id = :lotId AND p.status = 'PAID' " +
                   "AND p.paid_at BETWEEN :from AND :to " +
                   "GROUP BY DATE(p.paid_at) ORDER BY payDate ASC",
           nativeQuery = true)
    List<Object[]> getDailyRevenueByLot(
            @Param("lotId") Long lotId,
            @Param("from")  LocalDateTime from,
            @Param("to")    LocalDateTime to);
}