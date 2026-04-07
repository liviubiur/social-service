package com.liviubiur.socialservice.infrastructure.web.controller;

import com.liviubiur.socialservice.domain.model.ProfileLike;
import com.liviubiur.socialservice.domain.port.in.LikeInputPort;
import com.liviubiur.socialservice.infrastructure.web.dto.like.LikeRequest;
import com.liviubiur.socialservice.infrastructure.web.dto.like.LikeResponse;
import com.liviubiur.socialservice.infrastructure.web.mapper.LikeMapper;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import static org.springframework.http.HttpStatus.CREATED;

@RestController
@RequestMapping("/user")
public class LikeController {

    private final LikeInputPort likeInputPort;
    private final LikeMapper mapper;

    public LikeController(LikeInputPort likeInputPort, LikeMapper mapper) {
        this.likeInputPort = likeInputPort;
        this.mapper = mapper;
    }

    @PostMapping("/like")
    @ResponseStatus(CREATED)
    public LikeResponse like(@Valid @RequestBody LikeRequest request) {
        ProfileLike like = likeInputPort.recordLike(request.likerId(), request.likedId());
        return mapper.toResponse(like);
    }

}
