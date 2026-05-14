package com.parkease.notification.feign.client;

import com.parkease.notification.feign.dto.UserResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "auth-service")
public interface AuthFeignClient {
    @GetMapping("/api/v1/auth/users/{userId}")
    UserResponse getUserById(@PathVariable("userId") Long userId);
}
