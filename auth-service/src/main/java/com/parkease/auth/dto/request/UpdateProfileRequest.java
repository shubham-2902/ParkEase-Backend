package com.parkease.auth.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateProfileRequest {

    @Size(min = 2, max = 100, message = "Name must be 2–100 characters")
    private String fullName;

    private String phone;

    private String profilePicUrl;


}