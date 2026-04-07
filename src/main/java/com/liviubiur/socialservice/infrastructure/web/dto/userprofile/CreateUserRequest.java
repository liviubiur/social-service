package com.liviubiur.socialservice.infrastructure.web.dto.userprofile;

import jakarta.validation.constraints.*;

import java.util.Map;

public record CreateUserRequest(
        @NotNull(message = "Name is required")
        @NotBlank(message = "Name must not be blank")
        @Size(max = 100, message = "Name must not exceed 100 characters")
        String name,

        @NotNull(message = "Age is required")
        @Min(value = 18, message = "Minimum age is 18")
        @Max(value = 100, message = "Maximum age is 100")
        Integer age,

        @Size(max = 20, message = "Custom fields must not exceed 20 entries")
        Map<String, String> customFields
) {}
