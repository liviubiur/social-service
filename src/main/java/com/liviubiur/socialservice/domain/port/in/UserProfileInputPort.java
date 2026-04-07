package com.liviubiur.socialservice.domain.port.in;

import com.liviubiur.socialservice.domain.model.UserProfile;

import java.util.List;
import java.util.Map;

public interface UserProfileInputPort {

    UserProfile createUser(String name, int age, Map<String, String> customFields);
    UserProfile getUser(String userId);
    List<UserProfile> bulkCreateUsers(List<UserProfile> users);

}
