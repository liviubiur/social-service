package com.liviubiur.socialservice.domain.model;

import java.time.Instant;

public record ProfileLike(
        String likerId,
        String likedId,
        Instant likedAt
) {

    public static ProfileLike of(String likerId, String likedId) {
        return new ProfileLike(likerId, likedId, Instant.now());
    }

}
