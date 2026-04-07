package com.liviubiur.socialservice.application;

import com.liviubiur.socialservice.application.service.VisitService;
import com.liviubiur.socialservice.domain.exception.FraudUserException;
import com.liviubiur.socialservice.domain.exception.UserNotFoundException;
import com.liviubiur.socialservice.domain.model.ProfileVisit;
import com.liviubiur.socialservice.domain.model.UserProfile;
import com.liviubiur.socialservice.domain.port.in.FraudDetectionInputPort;
import com.liviubiur.socialservice.domain.port.out.UserProfileRepository;
import com.liviubiur.socialservice.domain.port.out.VisitRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class VisitServiceTest {

    private static final String UNKNOWN = "unknown";

    @Mock
    private VisitRepository visitRepository;

    @Mock
    private UserProfileRepository userProfileRepository;

    @Mock
    private FraudDetectionInputPort fraudDetectionInputPort;

    private VisitService visitService;

    private UserProfile validVisitor;
    private UserProfile validVisited;

    @BeforeEach
    void setup() {
        visitService = new VisitService(userProfileRepository, visitRepository, fraudDetectionInputPort);
        validVisitor = UserProfile.reconstruct("visitor_id", "Alice", 30, false, Map.of(), Instant.now());
        validVisited = UserProfile.reconstruct("visited_id", "John", 35, false, Map.of(), Instant.now());
    }

    @Test
    @DisplayName("Should save and trigger a fraud check")
    void recordVisit() {
        when(userProfileRepository.find(validVisitor.getId())).thenReturn(Optional.of(validVisitor));
        when(userProfileRepository.find(validVisited.getId())).thenReturn(Optional.of(validVisited));
        when(visitRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ProfileVisit result = visitService.recordVisit(validVisitor.getId(), validVisited.getId());

        assertThat(result.visitorId()).isEqualTo(validVisitor.getId());
        assertThat(result.visitedId()).isEqualTo(validVisited.getId());

        verify(visitRepository).save(any(ProfileVisit.class));
        verify(fraudDetectionInputPort).evaluateFraud(validVisitor.getId());
    }

    @Test
    @DisplayName("Should throw UserNotFoundException when visitor doesn't exist")
    void visitorNotFound() {
        when(userProfileRepository.find(UNKNOWN)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> visitService.recordVisit(UNKNOWN, validVisited.getId()))
                .isInstanceOf(UserNotFoundException.class);
        verifyNoInteractions(visitRepository, fraudDetectionInputPort);
    }

    @Test
    @DisplayName("Should throw UserNotFoundException when visited doesn't exist")
    void visitedNotFound() {
        when(userProfileRepository.find(validVisitor.getId())).thenReturn(Optional.of(validVisitor));
        when(userProfileRepository.find(validVisited.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> visitService.recordVisit(validVisitor.getId(), validVisited.getId()))
                .isInstanceOf(UserNotFoundException.class);
        verifyNoInteractions(visitRepository, fraudDetectionInputPort);
    }

    @Test
    @DisplayName("Should throw FraudUserException when visitor is marked as fraud")
    void fraudUser() {
        UserProfile fraudVisitor = validVisitor.markAsFraud();

        when(userProfileRepository.find(fraudVisitor.getId())).thenReturn(Optional.of(fraudVisitor));

        assertThatThrownBy(() -> visitService.recordVisit(fraudVisitor.getId(), validVisited.getId()))
                .isInstanceOf(FraudUserException.class);
        verifyNoInteractions(visitRepository, fraudDetectionInputPort);
    }

    @Test
    @DisplayName("getVisitorsOf should return a sorted visitors")
    void getVisitors() {
        when(userProfileRepository.find(validVisited.getId())).thenReturn(Optional.of(validVisited));

        ProfileVisit firstProfile = new ProfileVisit("up1", validVisited.getId(), Instant.now().minusSeconds(60));
        ProfileVisit secondProfile = new ProfileVisit("up2", validVisited.getId(), Instant.now().minusSeconds(60));
        when(visitRepository.findVisitors(validVisited.getId())).thenReturn(List.of(firstProfile, secondProfile));

        List<ProfileVisit> result = visitService.getVisitorsOf(validVisited.getId());

        assertThat(result).hasSize(2);
        assertThat(result.getFirst().visitorId()).isEqualTo(firstProfile.visitorId());
    }

    @Test
    @DisplayName("Should throw UserNotFoundException when trying to get visitors of an unknown user")
    void userNotFound() {
        when(userProfileRepository.find(UNKNOWN)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> visitService.getVisitorsOf(UNKNOWN))
                .isInstanceOf(UserNotFoundException.class);
    }

}
