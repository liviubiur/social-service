package com.liviubiur.socialservice.domain.port.out;

import com.liviubiur.socialservice.domain.model.UserProfile;

import java.util.List;
import java.util.Optional;

public interface UserProfileRepository {

    UserProfile save(UserProfile userProfile);
    Optional<UserProfile> find(String userId);
    List<UserProfile> saveAll(List<UserProfile> users);
    void markAsFraud(String userId);

}
