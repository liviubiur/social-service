package com.liviubiur.socialservice.infrastructure.web.dto.userprofile;

import java.util.Map;

public record UserProfileResponse(
        String id,
        String name,
        int age,
        boolean fraud,
        Map<String, String> customFields,
        String createdAt
) {}
