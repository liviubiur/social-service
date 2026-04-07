package com.liviubiur.socialservice.application.service;

import com.liviubiur.socialservice.domain.exception.FraudUserException;
import com.liviubiur.socialservice.domain.exception.UserNotFoundException;
import com.liviubiur.socialservice.domain.model.ProfileLike;
import com.liviubiur.socialservice.domain.model.UserProfile;
import com.liviubiur.socialservice.domain.port.in.FraudDetectionInputPort;
import com.liviubiur.socialservice.domain.port.in.LikeInputPort;
import com.liviubiur.socialservice.domain.port.out.LikeRepository;
import com.liviubiur.socialservice.domain.port.out.UserProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class LikeService implements LikeInputPort {

    private final LikeRepository likeRepository;
    private final UserProfileRepository userProfileRepository;
    private final FraudDetectionInputPort fraudDetectionInputPort;

    public LikeService(
            LikeRepository likeRepository,
            UserProfileRepository userProfileRepository,
            FraudDetectionInputPort fraudDetectionInputPort
    ) {
        this.likeRepository = likeRepository;
        this.userProfileRepository = userProfileRepository;
        this.fraudDetectionInputPort = fraudDetectionInputPort;
    }

    @Override
    public ProfileLike recordLike(String likerId, String likedId) {
        UserProfile liker = userProfileRepository.find(likerId)
                .orElseThrow(() -> new UserNotFoundException(likerId));

        if (liker.isFraud()) throw new FraudUserException(likerId);

        if (userProfileRepository.find(likedId).isEmpty()) {
            throw new UserNotFoundException(likedId);
        }

        ProfileLike like = ProfileLike.of(likerId, likedId);
        ProfileLike saved = likeRepository.save(like);

        fraudDetectionInputPort.evaluateFraud(likerId);

        return saved;
    }

}
