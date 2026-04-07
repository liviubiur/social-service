package com.liviubiur.socialservice.application.service;

import com.liviubiur.socialservice.domain.exception.UserNotFoundException;
import com.liviubiur.socialservice.domain.model.UserProfile;
import com.liviubiur.socialservice.domain.port.in.UserProfileInputPort;
import com.liviubiur.socialservice.domain.port.out.UserProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@Transactional
public class UserProfileService implements UserProfileInputPort {

    private final UserProfileRepository userProfileRepository;

    public UserProfileService(UserProfileRepository userProfileRepository) {
        this.userProfileRepository = userProfileRepository;
    }

    @Override
    public UserProfile createUser(String name, int age, Map<String, String> customFields) {
        UserProfile profile = UserProfile.create(name, age, customFields);

        return userProfileRepository.save(profile);
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfile getUser(String userId) {
        return userProfileRepository.find(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
    }

    @Override
    public List<UserProfile> bulkCreateUsers(List<UserProfile> users) {
        List<UserProfile> profiles = users.stream()
                .map(u -> UserProfile.create(u.getName(), u.getAge(), u.getCustomFields()))
                .toList();
        return userProfileRepository.saveAll(profiles);
    }

}
