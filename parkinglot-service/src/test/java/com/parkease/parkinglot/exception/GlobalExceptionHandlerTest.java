package com.parkease.parkinglot.exception;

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
    @DisplayName("Should map ParkingLotNotFoundException to 404")
    void handleNotFound_Returns404() {
        ParkingLotNotFoundException ex = new ParkingLotNotFoundException("Not found");
        ResponseEntity<Map<String, Object>> response = handler.handleNotFound(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).containsEntry("message", "Not found");
    }

    @Test
    @DisplayName("Should map UnauthorizedAccessException to 403")
    void handleUnauthorized_Returns403() {
        UnauthorizedAccessException ex = new UnauthorizedAccessException("Forbidden");
        ResponseEntity<Map<String, Object>> response = handler.handleUnauthorized(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("Should map ParkingLotNotApprovedException to 403 (Forbidden)")
    void handleNotApproved_Returns403() {
        ParkingLotNotApprovedException ex = new ParkingLotNotApprovedException("Not approved");
        ResponseEntity<Map<String, Object>> response = handler.handleNotApproved(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
