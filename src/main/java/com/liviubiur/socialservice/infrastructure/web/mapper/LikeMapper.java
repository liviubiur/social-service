package com.liviubiur.socialservice.infrastructure.web.mapper;

import com.liviubiur.socialservice.domain.model.ProfileLike;
import com.liviubiur.socialservice.infrastructure.web.dto.like.LikeResponse;
import org.springframework.stereotype.Component;

@Component
public class LikeMapper {

    public LikeResponse toResponse(ProfileLike like) {
        return new LikeResponse(
                like.likerId(),
                like.likedId(),
                like.likedAt().toString()
        );
    }

}
