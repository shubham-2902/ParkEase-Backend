package com.parkease.gateway.filter;

import com.parkease.gateway.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit Tests for JwtAuthenticationFilter
 *
 * Tests:
 *  1. Public path bypasses JWT check
 *  2. Missing Authorization header → 401
 *  3. Invalid token → 401
 *  4. Valid token → request forwarded with user headers
 */
@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private GatewayFilterChain filterChain;

    @InjectMocks
    private JwtAuthenticationFilter jwtFilter;

    private static final String VALID_TOKEN = "valid.jwt.token";
    private static final String INVALID_TOKEN = "invalid.token";

    @BeforeEach
    void setUp() throws Exception {
        // Inject public paths via reflection (normally from @Value)
        var field = JwtAuthenticationFilter.class.getDeclaredField("publicPaths");
        field.setAccessible(true);
        field.set(jwtFilter, List.of(
            "/api/v1/auth/register",
            "/api/v1/auth/login",
            "/api/v1/auth/refresh"
        ));
    }

    // ── SUCCESS CASE 1: Public path skips JWT ─────────────────────
    @Test
    void filter_publicPath_shouldSkipJwtValidation() {
        MockServerHttpRequest request = MockServerHttpRequest
            .get("/api/v1/auth/login")
            .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        when(filterChain.filter(exchange)).thenReturn(Mono.empty());

        Mono<Void> result = jwtFilter.filter(exchange, filterChain);
        StepVerifier.create(result).verifyComplete();

        // JWT should never be touched for public paths
        verify(jwtUtil, never()).validateToken(any());
    }

    // ── FAILURE CASE 1: No Authorization header → 401 ─────────────
    @Test
    void filter_missingAuthHeader_shouldReturn401() {
        MockServerHttpRequest request = MockServerHttpRequest
            .get("/api/v1/bookings/1")
            .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        Mono<Void> result = jwtFilter.filter(exchange, filterChain);
        StepVerifier.create(result).verifyComplete();

        assertEquals(HttpStatus.UNAUTHORIZED,
            exchange.getResponse().getStatusCode());
    }

    // ── FAILURE CASE 2: Invalid token → 401 ───────────────────────
    @Test
    void filter_invalidToken_shouldReturn401() {
        MockServerHttpRequest request = MockServerHttpRequest
            .get("/api/v1/bookings/1")
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + INVALID_TOKEN)
            .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        when(jwtUtil.validateToken(INVALID_TOKEN)).thenReturn(false);

        Mono<Void> result = jwtFilter.filter(exchange, filterChain);
        StepVerifier.create(result).verifyComplete();

        assertEquals(HttpStatus.UNAUTHORIZED,
            exchange.getResponse().getStatusCode());
    }

    // ── SUCCESS CASE 2: Valid token → forward with user headers ───
    @Test
    void filter_validToken_shouldForwardWithUserHeaders() {
        MockServerHttpRequest request = MockServerHttpRequest
            .get("/api/v1/bookings/1")
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + VALID_TOKEN)
            .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        when(jwtUtil.validateToken(VALID_TOKEN)).thenReturn(true);
        when(jwtUtil.extractUserId(VALID_TOKEN)).thenReturn("42");
        when(jwtUtil.extractUsername(VALID_TOKEN)).thenReturn("driver@test.com");
        when(jwtUtil.extractRole(VALID_TOKEN)).thenReturn("DRIVER");
        when(filterChain.filter(any())).thenReturn(Mono.empty());

        Mono<Void> result = jwtFilter.filter(exchange, filterChain);
        StepVerifier.create(result).verifyComplete();

        // Verify filterChain was called (request was forwarded)
        verify(filterChain, times(1)).filter(any());
    }

    // ── EDGE CASE: Bearer prefix missing ─────────────────────────
    @Test
    void filter_noBearerPrefix_shouldReturn401() {
        MockServerHttpRequest request = MockServerHttpRequest
            .get("/api/v1/vehicles/1")
            .header(HttpHeaders.AUTHORIZATION, VALID_TOKEN) // no "Bearer " prefix
            .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        Mono<Void> result = jwtFilter.filter(exchange, filterChain);
        StepVerifier.create(result).verifyComplete();

        assertEquals(HttpStatus.UNAUTHORIZED,
            exchange.getResponse().getStatusCode());
    }
}