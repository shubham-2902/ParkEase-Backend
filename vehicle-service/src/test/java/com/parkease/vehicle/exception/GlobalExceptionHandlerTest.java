package com.parkease.vehicle.exception;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("GlobalExceptionHandler Unit Tests")
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("Should map VehicleNotFoundException to 404")
    void handleNotFound_Returns404() {
        VehicleNotFoundException ex = new VehicleNotFoundException("Not found");
        ResponseEntity<Map<String, Object>> response = handler.handleNotFound(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("Should map DuplicateLicensePlateException to 409 (Conflict)")
    void handleDuplicate_Returns409() {
        DuplicateLicensePlateException ex = new DuplicateLicensePlateException("Exists");
        ResponseEntity<Map<String, Object>> response = handler.handleDuplicate(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    @DisplayName("Should map UnauthorizedVehicleAccessException to 403 (Forbidden)")
    void handleUnauthorized_Returns403() {
        UnauthorizedVehicleAccessException ex = new UnauthorizedVehicleAccessException("Denied");
        ResponseEntity<Map<String, Object>> response = handler.handleUnauthorized(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
