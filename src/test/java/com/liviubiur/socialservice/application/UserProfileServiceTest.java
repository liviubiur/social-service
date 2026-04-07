package com.liviubiur.socialservice.application;

import com.liviubiur.socialservice.application.service.UserProfileService;
import com.liviubiur.socialservice.domain.exception.InvalidUserProfileException;
import com.liviubiur.socialservice.domain.exception.UserNotFoundException;
import com.liviubiur.socialservice.domain.model.UserProfile;
import com.liviubiur.socialservice.domain.port.out.UserProfileRepository;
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
public class UserProfileServiceTest {

    @Mock
    private UserProfileRepository userProfileRepository;

    private UserProfileService userProfileService;

    @BeforeEach
    void setup() {
        userProfileService = new UserProfileService(userProfileRepository);
    }

    @Test
    @DisplayName("Create User with valid data should work")
    void createUser() {
        UserProfile expected = UserProfile.create(
                "Alice",
                30,
                Map.of("city", "Berlin")
        );
        when(userProfileRepository.save(any())).thenReturn(expected);

        UserProfile result = userProfileService.createUser(
                "Alice",
                30,
                Map.of("city", "Berlin")
        );

        assertThat(result.getName()).isEqualTo(expected.getName());
        assertThat(result.getAge()).isEqualTo(expected.getAge());
        verify(userProfileRepository).save(any(UserProfile.class));
    }

    @Test
    @DisplayName("Create User with invalid age should throw")
    void invalidAge() {
        assertThatThrownBy(() -> userProfileService.createUser(
                "Alice",
                10,
                null
        )).isInstanceOf(InvalidUserProfileException.class);
        verifyNoInteractions(userProfileRepository);
    }

    @Test
    @DisplayName("Create User with blank name should throw")
    void blankName() {
        assertThatThrownBy(() -> userProfileService.createUser(
                "",
                40,
                null
        )).isInstanceOf(InvalidUserProfileException.class);
        verifyNoInteractions(userProfileRepository);
    }

    @Test
    @DisplayName("Return the user if exists")
    void getUserById() {
        String userId = "id-1";

        UserProfile profile = UserProfile.reconstruct(userId, "Alice", 35, false, Map.of(), Instant.now());
        when(userProfileRepository.find(userId)).thenReturn(Optional.of(profile));

        UserProfile result = userProfileService.getUser(userId);
        assertThat(result.getId()).isEqualTo(userId);
        assertThat(result.getName()).isEqualTo(profile.getName());
    }

    @Test
    @DisplayName("Should throw UserNotFoundException if user doesn't exist")
    void userNotFound() {
        String unknownId = "unknownId";
        when(userProfileRepository.find(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userProfileService.getUser(unknownId))
                .isInstanceOf(UserNotFoundException.class)
                .hasMessageContaining(unknownId);
    }

    @Test
    @DisplayName("Should validate each profile and save on bulk create request")
    void bulkCreateRequest() {
        List<UserProfile> profiles = List.of(
                UserProfile.create("Beatrice", 30, null),
                UserProfile.create("John", 25, Map.of("role", "mod")),
                UserProfile.create("Steven", 45, null)
        );

        when(userProfileRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        List<UserProfile> result = userProfileService.bulkCreateUsers(profiles);

        assertThat(result).hasSize(3);
        assertThat(result).extracting(UserProfile::getName)
                .containsExactlyInAnyOrder("Beatrice", "John", "Steven");
        verify(userProfileRepository).saveAll(anyList());
        verify(userProfileRepository, never()).save(any());
    }

}
