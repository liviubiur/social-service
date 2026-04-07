package com.liviubiur.socialservice.infrastructure.web.dto.like;

import jakarta.validation.constraints.NotBlank;

public record LikeRequest(
        @NotBlank(message = "'likerId' must not be blank")
        String likerId,

        @NotBlank(message = "'likedIt' must not be blank")
        String likedId
) {}
