package com.parkease.booking.service;

import com.parkease.booking.dto.request.*;
import com.parkease.booking.dto.response.BookingResponse;
import com.parkease.booking.enums.BookingStatus;

import java.util.List;

public interface BookingService {

    BookingResponse createBooking(CreateBookingRequest request, Long userId);
    BookingResponse getBookingById(Long bookingId, Long userId);
    BookingResponse checkIn(Long bookingId, Long userId);
    BookingResponse checkOut(Long bookingId, Long userId);
    BookingResponse cancelBooking(Long bookingId, Long userId);
    BookingResponse extendBooking(Long bookingId,
                                   ExtendBookingRequest request,
                                   Long userId);

    List<BookingResponse> getBookingsByUser(Long userId);
    List<BookingResponse> getActiveBookingsByUser(Long userId);
    List<BookingResponse> getBookingsByLot(Long lotId);
    List<BookingResponse> getBookingsByStatus(BookingStatus status);
    List<BookingResponse> getBookingHistory(Long userId);
    List<Long> getOccupiedSpotIds(Long lotId, java.time.LocalDateTime start, java.time.LocalDateTime end);

    Double calculateFare(Long bookingId, Long userId);
    void   cancelExpiredBookings();
}