package com.liviubiur.socialservice.infrastructure.web.dto.visit;

import java.util.List;

public record VisitorListResponse(
        String userId,
        int totalVisitors,
        List<VisitResponse> visitors
) {}
