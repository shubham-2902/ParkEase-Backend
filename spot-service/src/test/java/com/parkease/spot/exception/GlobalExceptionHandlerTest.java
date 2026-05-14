package com.parkease.spot.exception;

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
    @DisplayName("Should map SpotNotFoundException to 404")
    void handleNotFound_Returns404() {
        SpotNotFoundException ex = new SpotNotFoundException("Not found");
        ResponseEntity<Map<String, Object>> response = handler.handleNotFound(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("Should map DuplicateSpotNumberException to 409 (Conflict)")
    void handleDuplicate_Returns409() {
        DuplicateSpotNumberException ex = new DuplicateSpotNumberException("Exists");
        ResponseEntity<Map<String, Object>> response = handler.handleDuplicate(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    @DisplayName("Should map SpotNotAvailableException to 409 (Conflict)")
    void handleNotAvailable_Returns409() {
        SpotNotAvailableException ex = new SpotNotAvailableException("Occupied");
        ResponseEntity<Map<String, Object>> response = handler.handleNotAvailable(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }
}
