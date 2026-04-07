package com.liviubiur.socialservice.infrastructure.web.dto.like;

public record LikeResponse(
        String likerId,
        String likedId,
        String likedAt
) {}
