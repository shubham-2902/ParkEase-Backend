package com.parkease.booking.service.impl;

import com.parkease.booking.dto.request.CreateBookingRequest;
import com.parkease.booking.dto.request.ExtendBookingRequest;
import com.parkease.booking.dto.response.BookingResponse;
import com.parkease.booking.entity.Booking;
import com.parkease.booking.enums.BookingStatus;
import com.parkease.booking.enums.BookingType;
import com.parkease.booking.exception.BookingNotAllowedException;
import com.parkease.booking.feign.client.AuthFeignClient;
import com.parkease.booking.feign.client.ParkingLotFeignClient;
import com.parkease.booking.feign.client.SpotFeignClient;
import com.parkease.booking.feign.client.VehicleFeignClient;
import com.parkease.booking.feign.dto.ParkingLotResponse;
import com.parkease.booking.feign.dto.SpotResponse;
import com.parkease.booking.feign.dto.UserResponse;
import com.parkease.booking.feign.dto.VehicleResponse;
import com.parkease.booking.messaging.BookingEventPublisher;
import com.parkease.booking.repository.BookingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.time.LocalTime;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("BookingServiceImpl Unit Tests")
class BookingServiceImplTest {

    @Mock private BookingRepository bookingRepository;
    @Mock private VehicleFeignClient vehicleFeignClient;
    @Mock private SpotFeignClient spotFeignClient;
    @Mock private ParkingLotFeignClient lotFeignClient;
    @Mock private AuthFeignClient authFeignClient;
    @Mock private BookingEventPublisher eventPublisher;

    @InjectMocks
    private BookingServiceImpl bookingService;

    private CreateBookingRequest createRequest;
    private VehicleResponse vehicleResponse;
    private SpotResponse spotResponse;
    private ParkingLotResponse lotResponse;
    private UserResponse userResponse;
    private Booking booking;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(bookingService, "gracePeriodMinutes", 30);

        createRequest = new CreateBookingRequest();
        createRequest.setVehicleId(1L);
        createRequest.setLotId(1L);
        createRequest.setSpotId(1L);
        createRequest.setBookingType(BookingType.PRE_BOOKING);
        createRequest.setStartTime(LocalDateTime.now().plusHours(1).withSecond(0).withNano(0));
        createRequest.setEndTime(LocalDateTime.now().plusHours(3).withSecond(0).withNano(0));

        vehicleResponse = new VehicleResponse();
        vehicleResponse.setId(1L);
        vehicleResponse.setOwnerId(1L);
        vehicleResponse.setIsActive(true);
        vehicleResponse.setLicensePlate("XYZ1234");
        vehicleResponse.setVehicleType("FOUR_WHEELER");

        spotResponse = new SpotResponse();
        spotResponse.setId(1L);
        spotResponse.setPricePerHour(10.0);

        lotResponse = new ParkingLotResponse();
        lotResponse.setId(1L);
        lotResponse.setOpenTime(LocalTime.of(0, 0));
        lotResponse.setCloseTime(LocalTime.of(23, 59));

        userResponse = UserResponse.builder().id(1L).email("test@example.com").build();

        booking = Booking.builder()
                .id(1L).userId(1L).vehicleId(1L).lotId(1L).spotId(1L)
                .status(BookingStatus.RESERVED)
                .startTime(createRequest.getStartTime())
                .endTime(createRequest.getEndTime())
                .pricePerHour(10.0)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("Create Booking - Success")
    void createBooking_Success() {
        when(vehicleFeignClient.getVehicleById(1L)).thenReturn(vehicleResponse);
        when(bookingRepository.countOverlappingBookings(any(), any(), any())).thenReturn(0L);
        when(spotFeignClient.getSpotById(1L)).thenReturn(spotResponse);
        when(lotFeignClient.getLotById(1L)).thenReturn(lotResponse);
        when(bookingRepository.save(any(Booking.class))).thenReturn(booking);
        when(authFeignClient.getUserById(1L)).thenReturn(userResponse);

        BookingResponse response = bookingService.createBooking(createRequest, 1L);

        assertThat(response).isNotNull();
        verify(eventPublisher).publishBookingEvent(any(), eq("BOOKING_CREATED"), any(), any());
    }

    @Test
    @DisplayName("Create Booking - Overlapping Time Window")
    void createBooking_Overlapping_ThrowsException() {
        when(vehicleFeignClient.getVehicleById(1L)).thenReturn(vehicleResponse);
        when(bookingRepository.countOverlappingBookings(any(), any(), any())).thenReturn(1L);

        assertThrows(BookingNotAllowedException.class, () -> bookingService.createBooking(createRequest, 1L));
    }

    @Test
    @DisplayName("Create Booking - Deactivated Vehicle")
    void createBooking_DeactivatedVehicle_ThrowsException() {
        vehicleResponse.setIsActive(false);
        when(vehicleFeignClient.getVehicleById(1L)).thenReturn(vehicleResponse);

        assertThrows(BookingNotAllowedException.class, () -> bookingService.createBooking(createRequest, 1L));
    }

    @Test
    @DisplayName("Create Booking - Operating Hours Violation")
    void createBooking_OperatingHours_ThrowsException() {
        lotResponse.setOpenTime(LocalTime.of(9, 0));
        lotResponse.setCloseTime(LocalTime.of(17, 0));
        createRequest.setStartTime(LocalDateTime.now().with(LocalTime.of(18, 0)));
        createRequest.setEndTime(LocalDateTime.now().with(LocalTime.of(20, 0)));

        when(vehicleFeignClient.getVehicleById(1L)).thenReturn(vehicleResponse);
        when(bookingRepository.countOverlappingBookings(any(), any(), any())).thenReturn(0L);
        when(spotFeignClient.getSpotById(1L)).thenReturn(spotResponse);
        when(lotFeignClient.getLotById(1L)).thenReturn(lotResponse);

        assertThrows(BookingNotAllowedException.class, () -> bookingService.createBooking(createRequest, 1L));
    }

    @Test
    @DisplayName("Check In - Wrong Status")
    void checkIn_WrongStatus_ThrowsException() {
        booking.setStatus(BookingStatus.ACTIVE);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        assertThrows(BookingNotAllowedException.class, () -> bookingService.checkIn(1L, 1L));
    }

    @Test
    @DisplayName("Cancel Booking - Success")
    void cancelBooking_Success() {
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any())).thenReturn(booking);
        when(authFeignClient.getUserById(1L)).thenReturn(userResponse);

        bookingService.cancelBooking(1L, 1L);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        verify(eventPublisher).publishBookingEvent(any(), eq("BOOKING_CANCELLED"), any(), any());
    }

    @Test
    @DisplayName("Extend Booking - Success")
    void extendBooking_Success() {
        booking.setStatus(BookingStatus.ACTIVE);
        ExtendBookingRequest extend = new ExtendBookingRequest();
        extend.setNewEndTime(booking.getEndTime().plusHours(1));

        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        when(bookingRepository.countOverlappingBookings(any(), any(), any())).thenReturn(0L);
        when(bookingRepository.save(any(Booking.class))).thenReturn(booking);
        when(authFeignClient.getUserById(1L)).thenReturn(userResponse);

        bookingService.extendBooking(1L, extend, 1L);
        assertThat(booking.getEndTime()).isEqualTo(extend.getNewEndTime());
    }

    @Test
    @DisplayName("Auto-Cancel Expired Bookings")
    void cancelExpiredBookings_Success() {
        when(bookingRepository.findExpiredPreBookings(any())).thenReturn(List.of(booking));
        when(authFeignClient.getUserById(1L)).thenReturn(userResponse);

        bookingService.cancelExpiredBookings();
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        verify(eventPublisher).publishBookingEvent(any(), eq("BOOKING_EXPIRED"), any(), any());
    }
}
