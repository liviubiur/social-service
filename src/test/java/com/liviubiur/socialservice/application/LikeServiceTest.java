package com.liviubiur.socialservice.application;

import com.liviubiur.socialservice.application.service.LikeService;
import com.liviubiur.socialservice.domain.exception.FraudUserException;
import com.liviubiur.socialservice.domain.exception.UserNotFoundException;
import com.liviubiur.socialservice.domain.model.ProfileLike;
import com.liviubiur.socialservice.domain.model.UserProfile;
import com.liviubiur.socialservice.domain.port.in.FraudDetectionInputPort;
import com.liviubiur.socialservice.domain.port.out.LikeRepository;
import com.liviubiur.socialservice.domain.port.out.UserProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class LikeServiceTest {

    private static final String UNKNOWN = "unknown";

    @Mock
    private LikeRepository likeRepository;

    @Mock
    private UserProfileRepository userProfileRepository;

    @Mock
    private FraudDetectionInputPort fraudDetectionInputPort;

    private LikeService likeService;

    private UserProfile validLiker;
    private UserProfile validLiked;

    @BeforeEach
    void setup() {
        likeService = new LikeService(likeRepository, userProfileRepository, fraudDetectionInputPort);
        validLiker = UserProfile.reconstruct("liker_id", "Alice", 30, false, Map.of(), Instant.now());
        validLiked = UserProfile.reconstruct("liked_id", "John", 35, false, Map.of(), Instant.now());
    }

    @Test
    @DisplayName("Should save an trigger fraud check with valid user")
    void validUser() {
        when(userProfileRepository.find(validLiker.getId())).thenReturn(Optional.of(validLiker));
        when(userProfileRepository.find(validLiked.getId())).thenReturn(Optional.of(validLiked));
        when(likeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ProfileLike result = likeService.recordLike(validLiker.getId(), validLiked.getId());

        assertThat(result.likerId()).isEqualTo(validLiker.getId());
        assertThat(result.likedId()).isEqualTo(validLiked.getId());

        verify(likeRepository).save(any(ProfileLike.class));
        verify(fraudDetectionInputPort).evaluateFraud(validLiker.getId());
    }

    @Test
    @DisplayName("Should throw UserNotFoundException when liker user doesn't exist")
    void likerUserNotFound() {
        when(userProfileRepository.find(UNKNOWN)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> likeService.recordLike(UNKNOWN, validLiked.getId()))
                .isInstanceOf(UserNotFoundException.class);
        verifyNoInteractions(likeRepository, fraudDetectionInputPort);
    }

    @Test
    @DisplayName("Should throw UserNotFoundException when liked user doesn't exist")
    void likedUserNotFound() {
        when(userProfileRepository.find(validLiker.getId())).thenReturn(Optional.of(validLiker));
        when(userProfileRepository.find(UNKNOWN)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> likeService.recordLike(validLiker.getId(), UNKNOWN))
                .isInstanceOf(UserNotFoundException.class);
        verifyNoInteractions(likeRepository, fraudDetectionInputPort);
    }

    @Test
    @DisplayName("Should throw FraudUserException when liked user doesn't exist")
    void fraudUser() {
        UserProfile fraudLiker = validLiker.markAsFraud();
        when(userProfileRepository.find(validLiker.getId())).thenReturn(Optional.of(fraudLiker));

        assertThatThrownBy(() -> likeService.recordLike(fraudLiker.getId(), validLiked.getId()))
                .isInstanceOf(FraudUserException.class);

        verifyNoInteractions(likeRepository, fraudDetectionInputPort);
    }

    @Test
    @DisplayName("Timestamp should be set before or at now")
    void recordLike() {
        when(userProfileRepository.find(validLiker.getId())).thenReturn(Optional.of(validLiker));
        when(userProfileRepository.find(validLiked.getId())).thenReturn(Optional.of(validLiked));
        when(likeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Instant before = Instant.now();
        ProfileLike result = likeService.recordLike(validLiker.getId(), validLiked.getId());
        Instant after = Instant.now();

        assertThat(result.likedAt()).isBetween(before, after);
    }

}
