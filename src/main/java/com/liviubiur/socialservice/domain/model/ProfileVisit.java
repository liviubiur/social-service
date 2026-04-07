package com.liviubiur.socialservice.domain.model;

import java.time.Instant;

public record ProfileVisit(
        String visitorId,
        String visitedId,
        Instant visitedAt
) {

    public ProfileVisit {
        if (visitorId.equals(visitedId)) throw new IllegalArgumentException("A user cannot visit their own profile");
    }

    public static ProfileVisit of(String visitorId, String visitedId) {
        return new ProfileVisit(visitorId, visitedId, Instant.now());
    }

}
