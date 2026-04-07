package com.liviubiur.socialservice.domain.port.out;

import com.liviubiur.socialservice.domain.model.ProfileLike;

import java.time.Instant;

public interface LikeRepository {

    ProfileLike save(ProfileLike like);
    long countDistinctLikes(String likerId, Instant since);

}
