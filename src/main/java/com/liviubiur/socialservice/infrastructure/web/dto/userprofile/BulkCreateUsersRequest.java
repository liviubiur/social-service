package com.liviubiur.socialservice.infrastructure.web.dto.userprofile;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record BulkCreateUsersRequest(
        @NotNull
        @Size(min = 2, max = 1000, message = "Batch size must be between 2 and 1000")
        List<CreateUserRequest> users
) {}
