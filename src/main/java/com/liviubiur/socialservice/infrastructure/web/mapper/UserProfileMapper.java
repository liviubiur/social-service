package com.liviubiur.socialservice.infrastructure.web.mapper;

import com.liviubiur.socialservice.domain.model.UserProfile;
import com.liviubiur.socialservice.infrastructure.web.dto.userprofile.UserProfileResponse;
import org.springframework.stereotype.Component;

@Component
public class UserProfileMapper {

    public UserProfileResponse toResponse(UserProfile profile) {
        return new UserProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getAge(),
                profile.isFraud(),
                profile.getCustomFields(),
                profile.getCreatedAt().toString()
        );
    }

}
