package com.liviubiur.socialservice.domain.port.in;

import com.liviubiur.socialservice.domain.model.ProfileVisit;

import java.util.List;

public interface VisitInputPort {

    ProfileVisit recordVisit(String visitorId, String visitedId);
    List<ProfileVisit> getVisitorsOf(String userId);

}
