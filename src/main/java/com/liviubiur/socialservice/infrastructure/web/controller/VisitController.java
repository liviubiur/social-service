package com.liviubiur.socialservice.infrastructure.web.controller;

import com.liviubiur.socialservice.domain.model.ProfileVisit;
import com.liviubiur.socialservice.domain.port.in.VisitInputPort;
import com.liviubiur.socialservice.infrastructure.web.dto.visit.VisitRequest;
import com.liviubiur.socialservice.infrastructure.web.dto.visit.VisitResponse;
import com.liviubiur.socialservice.infrastructure.web.dto.visit.VisitorListResponse;
import com.liviubiur.socialservice.infrastructure.web.mapper.VisitMapper;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.springframework.http.HttpStatus.CREATED;

@RestController
@RequestMapping("/user")
public class VisitController {

    private final VisitInputPort visitInputPort;
    private final VisitMapper mapper;

    public VisitController(VisitInputPort visitInputPort, VisitMapper mapper) {
        this.visitInputPort = visitInputPort;
        this.mapper = mapper;
    }

    @PostMapping("/visit")
    @ResponseStatus(CREATED)
    public VisitResponse visit(@Valid @RequestBody VisitRequest request) {
        ProfileVisit visit = visitInputPort.recordVisit(request.visitorId(), request.visitedId());

        return mapper.toResponse(visit);
    }

    @GetMapping("/{userId}/visitors")
    public VisitorListResponse getVisitors(@PathVariable String userId) {
        List<ProfileVisit> visits = visitInputPort.getVisitorsOf(userId);

        return mapper.toListResponse(userId, visits);
    }

}
