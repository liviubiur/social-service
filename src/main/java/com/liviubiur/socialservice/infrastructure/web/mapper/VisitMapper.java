package com.liviubiur.socialservice.infrastructure.web.mapper;

import com.liviubiur.socialservice.domain.model.ProfileVisit;
import com.liviubiur.socialservice.infrastructure.web.dto.visit.VisitResponse;
import com.liviubiur.socialservice.infrastructure.web.dto.visit.VisitorListResponse;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class VisitMapper {

    public VisitResponse toResponse(ProfileVisit visit) {
        return new VisitResponse(
                visit.visitorId(),
                visit.visitedId(),
                visit.visitedAt().toString()
        );
    }

    public VisitorListResponse toListResponse(String userId, List<ProfileVisit> visits) {
        List<VisitResponse> visitResponses = visits.stream()
                .map(this::toResponse)
                .toList();

        return new VisitorListResponse(userId, visitResponses.size(), visitResponses);
    }

}
