package com.liviubiur.socialservice.infrastructure.web.dto.visit;

import jakarta.validation.constraints.NotBlank;

public record VisitRequest(
        @NotBlank(message = "visitorId must not be blank")
        String visitorId,

        @NotBlank(message = "visitedId must not be blank")
        String visitedId
) {}
