package com.parkease.payment.exception;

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
    @DisplayName("Should map PaymentNotFoundException to 404")
    void handleNotFound_Returns404() {
        PaymentNotFoundException ex = new PaymentNotFoundException("Not found");
        ResponseEntity<Map<String, Object>> response = handler.handleNotFound(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @DisplayName("Should map PaymentAlreadyProcessedException to 409 (Conflict)")
    void handleAlreadyProcessed_Returns409() {
        PaymentAlreadyProcessedException ex = new PaymentAlreadyProcessedException("Done");
        ResponseEntity<Map<String, Object>> response = handler.handleAlreadyProcessed(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    @DisplayName("Should map SignatureVerificationException to 401 (Unauthorized)")
    void handleSignatureInvalid_Returns401() {
        SignatureVerificationException ex = new SignatureVerificationException("Invalid");
        ResponseEntity<Map<String, Object>> response = handler.handleSignatureInvalid(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
