package com.liviubiur.socialservice.infrastructure.web.dto.visit;

public record VisitResponse(
        String visitorId,
        String visitedId,
        String visitedAt
) {}
