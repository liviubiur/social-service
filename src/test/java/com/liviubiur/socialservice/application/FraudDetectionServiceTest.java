package com.liviubiur.socialservice.application;

import com.liviubiur.socialservice.application.service.FraudDetectionService;
import com.liviubiur.socialservice.domain.model.UserProfile;
import com.liviubiur.socialservice.domain.port.out.LikeRepository;
import com.liviubiur.socialservice.domain.port.out.UserProfileRepository;
import com.liviubiur.socialservice.domain.port.out.VisitRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class FraudDetectionServiceTest {

    @Mock
    private UserProfileRepository userProfileRepository;

    @Mock
    private VisitRepository visitRepository;

    @Mock
    private LikeRepository likeRepository;

    private FraudDetectionService fraudDetectionService;
    private UserProfile userProfile;

    @BeforeEach
    void setup() {
        fraudDetectionService = new FraudDetectionService(
                userProfileRepository, visitRepository, likeRepository
        );
        userProfile = UserProfile.reconstruct(
                "user-1", "Test", 30, false, Map.of(), Instant.now()
        );
    }

    @Test
    @DisplayName("Should mark user as fraud when 100 visits and likes occur within 10 minutes")
    void notFraudUser() {
        String userId = userProfile.getId();

        when(userProfileRepository.find(userId)).thenReturn(Optional.of(userProfile));
        when(visitRepository.countDistinctVisits(eq(userId), any())).thenReturn(100L);
        when(likeRepository.countDistinctLikes(eq(userId), any())).thenReturn(100L);

        fraudDetectionService.evaluateFraud(userId);

        verify(userProfileRepository).markAsFraud(userId);
    }

    @Test
    @DisplayName("Should skip queries when the user is marked as fraud")
    void fraudUser() {
        UserProfile fraudUser = userProfile.markAsFraud();

        when(userProfileRepository.find(fraudUser.getId())).thenReturn(Optional.of(fraudUser));

        fraudDetectionService.evaluateFraud(fraudUser.getId());

        verifyNoInteractions(visitRepository, likeRepository);
        verify(userProfileRepository, never()).markAsFraud(any());

    }

    @Test
    @DisplayName("Should do nothing if the user doesn't exist")
    void userNotFound() {
        when(userProfileRepository.find("unknown")).thenReturn(Optional.empty());

        fraudDetectionService.evaluateFraud("unknown");

        verifyNoInteractions(visitRepository, likeRepository);
    }

    @Test
    @DisplayName("Should mark as fraud for 150 visits and 200 likes")
    void markAsFraud() {
        String userId = userProfile.getId();

        when(userProfileRepository.find(userId)).thenReturn(Optional.of(userProfile));
        when(visitRepository.countDistinctVisits(eq(userId), any())).thenReturn(150L);
        when(likeRepository.countDistinctLikes(eq(userId), any())).thenReturn(200L);

        fraudDetectionService.evaluateFraud(userId);

        verify(userProfileRepository).markAsFraud(userId);
    }

}
