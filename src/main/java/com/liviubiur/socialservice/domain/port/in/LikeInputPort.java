package com.liviubiur.socialservice.domain.port.in;

import com.liviubiur.socialservice.domain.model.ProfileLike;

public interface LikeInputPort {

    ProfileLike recordLike(String likerId, String likedId);

}
