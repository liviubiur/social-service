package com.liviubiur.socialservice.domain.port.out;

import com.liviubiur.socialservice.domain.model.ProfileVisit;

import java.time.Instant;
import java.util.List;

public interface VisitRepository {

    ProfileVisit save(ProfileVisit visit);
    long countDistinctVisits(String visitorId, Instant since);
    List<ProfileVisit> findVisitors(String visitedId);

}
