package com.liviubiur.socialservice.application.service;

import com.liviubiur.socialservice.domain.port.in.FraudDetectionInputPort;
import com.liviubiur.socialservice.domain.port.out.LikeRepository;
import com.liviubiur.socialservice.domain.port.out.UserProfileRepository;
import com.liviubiur.socialservice.domain.port.out.VisitRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class FraudDetectionService implements FraudDetectionInputPort {

    private static final Logger log = LoggerFactory.getLogger(FraudDetectionService.class);
    private static final long OBSERVATION_WINDOW_MINUTES = 10L;
    private static final long FRAUD_THRESHOLD = 100L;

    private final UserProfileRepository userProfileRepository;
    private final VisitRepository visitRepository;
    private final LikeRepository likeRepository;

    public FraudDetectionService(
            UserProfileRepository userProfileRepository,
            VisitRepository visitRepository,
            LikeRepository likeRepository
    ) {
        this.userProfileRepository = userProfileRepository;
        this.visitRepository = visitRepository;
        this.likeRepository = likeRepository;
    }

    @Override
    @Async("fraudEvaluationExecutor")
    @Transactional
    public void evaluateFraud(String userId) {
        userProfileRepository.find(userId).ifPresent(user -> {
            if (user.isFraud()) {
                return;
            }
            Instant intervalStart = user.getCreatedAt();
            Instant intervalEnd = intervalStart.plusSeconds(OBSERVATION_WINDOW_MINUTES * 60);

            long visitCount = visitRepository.countDistinctVisits(userId, intervalStart);
            long likeCount = likeRepository.countDistinctLikes(userId, intervalStart);

            log.debug("Fraud check for user={}: visits={}, likes={}, window=[{}, {}]",
                    userId, visitCount, likeCount, intervalStart, intervalEnd);

            boolean isFraud = visitCount >= FRAUD_THRESHOLD && likeCount >= FRAUD_THRESHOLD;

            if (isFraud) {
                log.warn("Fraud detected: userId={}, visits={}, likes={}", userId, visitCount, likeCount);
                userProfileRepository.markAsFraud(userId);
            }
        });
    }

}
