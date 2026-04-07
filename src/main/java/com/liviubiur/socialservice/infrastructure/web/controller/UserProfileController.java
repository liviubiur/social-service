package com.liviubiur.socialservice.infrastructure.web.controller;

import com.liviubiur.socialservice.domain.model.UserProfile;
import com.liviubiur.socialservice.domain.port.in.UserProfileInputPort;
import com.liviubiur.socialservice.infrastructure.web.dto.userprofile.BulkCreateUsersRequest;
import com.liviubiur.socialservice.infrastructure.web.dto.userprofile.CreateUserRequest;
import com.liviubiur.socialservice.infrastructure.web.dto.userprofile.UserProfileResponse;
import com.liviubiur.socialservice.infrastructure.web.mapper.UserProfileMapper;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.springframework.http.HttpStatus.CREATED;

@RestController
@RequestMapping("/api/v1/users")
public class UserProfileController {

    private final UserProfileInputPort userProfileInputPort;
    private final UserProfileMapper mapper;

    public UserProfileController(UserProfileInputPort userProfile, UserProfileMapper mapper) {
        this.userProfileInputPort = userProfile;
        this.mapper = mapper;
    }

    @PostMapping
    @ResponseStatus(CREATED)
    public UserProfileResponse createUser(
            @Valid @RequestBody CreateUserRequest request
    ) {
        UserProfile profile = userProfileInputPort
                .createUser(
                        request.name(),
                        request.age(),
                        request.customFields()
                );

        return mapper.toResponse(profile);
    }

    @GetMapping("/{userId}")
    public UserProfileResponse getUser(@PathVariable String userId) {
        UserProfile profile = userProfileInputPort.getUser(userId);

        return mapper.toResponse(profile);
    }

    @PostMapping("/bulk")
    @ResponseStatus(CREATED)
    public List<UserProfileResponse> bulkCreateUsers(
            @Valid @RequestBody BulkCreateUsersRequest request
    ) {
        List<UserProfile> profiles = userProfileInputPort.bulkCreateUsers(
                request.users().stream()
                        .map(u -> UserProfile.create(
                                u.name(), u.age(), u.customFields()))
                        .toList());

        return profiles.stream()
                .map(mapper::toResponse)
                .toList();
    }

}
