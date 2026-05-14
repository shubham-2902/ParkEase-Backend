package com.parkease.gateway.filter;

import com.parkease.gateway.util.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Global JWT Authentication Filter
 *
 * Applied to EVERY request passing through the gateway.
 * Skips public endpoints (login, register, search).
 * Validates JWT for all protected endpoints.
 * Forwards userId and role as headers to downstream services.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)   // Run FIRST before other filters
public class JwtAuthenticationFilter implements GlobalFilter {

    private static final Logger logger =
        LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private static final String BEARER_PREFIX = "Bearer ";
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    @Autowired
    private JwtUtil jwtUtil;

    // Paths that do NOT require JWT — defined in application.yml
    @Value("${app.security.public-paths:}")
    private List<String> publicPaths;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {

        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        String method = request.getMethod().toString();

        logger.debug("Gateway received: {} {}", method, path);

        // ── STEP 1: Check if this is a public endpoint ──────────────
        if (isPublicPath(path, method)) {
            logger.debug("Public path, skipping JWT validation: {}", path);
            return chain.filter(exchange);
        }

        // ── STEP 2: Extract Authorization header ────────────────────
        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            logger.warn("Missing or invalid Authorization header for path: {}", path);
            return rejectRequest(exchange, HttpStatus.UNAUTHORIZED,
                    "Missing Authorization header");
        }

        // ── STEP 3: Extract and validate JWT token ──────────────────
        String token = authHeader.substring(BEARER_PREFIX.length());

        if (!jwtUtil.validateToken(token)) {
            logger.warn("Invalid or expired JWT token for path: {}", path);
            return rejectRequest(exchange, HttpStatus.UNAUTHORIZED,
                    "Invalid or expired token");
        }

        // ── STEP 4: Extract user info and forward as headers ─────────
        // Downstream services can read these headers instead of
        // re-validating the token themselves
        String userId   = jwtUtil.extractUserId(token);
        String username = jwtUtil.extractUsername(token);
        String role     = jwtUtil.extractRole(token);

        logger.debug("JWT valid — userId: {}, role: {}, path: {}",
                userId, role, path);

        // Mutate request: add user info as headers for downstream services
        ServerHttpRequest mutatedRequest = request.mutate()
                .header("X-User-Id",   userId)
                .header("X-Username",  username)
                .header("X-User-Role", role)
                .build();

        return chain.filter(exchange.mutate().request(mutatedRequest).build());
    }

    /**
     * Checks if the request path matches any public (unauthenticated) path.
     */
    private boolean isPublicPath(String requestPath, String method) {
        // Safety: Manager and Admin paths should NEVER be public
        if (requestPath.contains("/manager") || requestPath.contains("/admin")) {
            return false;
        }

        // Special handling for Lots and Spots: GET is public, POST/PUT/DELETE is not
        if (requestPath.startsWith("/api/v1/lots") || requestPath.startsWith("/api/v1/spots")) {
            if (!"GET".equalsIgnoreCase(method)) {
                return false;
            }
        }

        return publicPaths.stream()
                .anyMatch(pattern -> pathMatcher.match(pattern, requestPath));
    }

    /**
     * Rejects the request with the given HTTP status and message.
     */
    private Mono<Void> rejectRequest(ServerWebExchange exchange,
                                      HttpStatus status,
                                      String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().add("Content-Type", "application/json");

        // Simple JSON error body
        String body = String.format(
            "{\"error\": \"%s\", \"status\": %d, \"path\": \"%s\"}",
            message,
            status.value(),
            exchange.getRequest().getURI().getPath()
        );

        var bufferFactory = response.bufferFactory();
        var dataBuffer = bufferFactory.wrap(body.getBytes());
        return response.writeWith(Mono.just(dataBuffer));
    }
}