package com.parkease.auth.dto.response;

import com.parkease.auth.enums.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {
    private Long id;
    private String fullName;
    private String email;
    private String phone;
    private Role role;

    private String profilePicUrl;
    private Boolean isActive;
    private String provider;
    private LocalDateTime createdAt;
}