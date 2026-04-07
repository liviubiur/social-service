package com.liviubiur.socialservice.application.service;

import com.liviubiur.socialservice.domain.exception.FraudUserException;
import com.liviubiur.socialservice.domain.exception.UserNotFoundException;
import com.liviubiur.socialservice.domain.model.ProfileVisit;
import com.liviubiur.socialservice.domain.model.UserProfile;
import com.liviubiur.socialservice.domain.port.in.FraudDetectionInputPort;
import com.liviubiur.socialservice.domain.port.in.VisitInputPort;
import com.liviubiur.socialservice.domain.port.out.UserProfileRepository;
import com.liviubiur.socialservice.domain.port.out.VisitRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class VisitService implements VisitInputPort {

    private final UserProfileRepository userProfileRepository;
    private final VisitRepository visitRepository;
    private final FraudDetectionInputPort fraudDetectionInputPort;

    public VisitService(
            UserProfileRepository userProfileRepository,
            VisitRepository visitRepository,
            FraudDetectionInputPort fraudDetectionInputPort
    ) {
        this.userProfileRepository = userProfileRepository;
        this.visitRepository = visitRepository;
        this.fraudDetectionInputPort = fraudDetectionInputPort;
    }

    @Override
    public ProfileVisit recordVisit(String visitorId, String visitedId) {
        UserProfile visitor = userProfileRepository.find(visitorId)
                .orElseThrow(() -> new UserNotFoundException(visitorId));

        if (visitor.isFraud()) throw new FraudUserException(visitorId);

        if (userProfileRepository.find(visitedId).isEmpty())
            throw new UserNotFoundException(visitedId);

        ProfileVisit visit = ProfileVisit.of(visitorId, visitedId);
        ProfileVisit saved = visitRepository.save(visit);

        fraudDetectionInputPort.evaluateFraud(visitorId);

        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProfileVisit> getVisitorsOf(String userId) {
        if (userProfileRepository.find(userId).isEmpty())
            throw new UserNotFoundException(userId);

        return visitRepository.findVisitors(userId);
    }

}
