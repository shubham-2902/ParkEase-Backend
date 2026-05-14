package com.parkease.booking.feign.client;

import com.parkease.booking.feign.dto.UserResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "auth-service")
public interface AuthFeignClient {

    @GetMapping("/api/v1/auth/users/{userId}")
    UserResponse getUserById(@PathVariable("userId") Long userId);
}
