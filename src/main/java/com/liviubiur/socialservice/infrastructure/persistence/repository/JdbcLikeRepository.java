package com.liviubiur.socialservice.infrastructure.persistence.repository;

import com.liviubiur.socialservice.domain.model.ProfileLike;
import com.liviubiur.socialservice.domain.port.out.LikeRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;

@Repository
public class JdbcLikeRepository implements LikeRepository {

    private static final String INSERT_SQL = """
            INSERT INTO profile_likes (liker_id, liked_id, liked_at) VALUES (?, ?, ?)
            """;

    private static final String COUNT_DISTINCT_LIKED_SQL = """
            SELECT COUNT(DISTINCT liked_id) FROM profile_likes WHERE liker_id = ? AND liked_at >= ?
            """;

    private final JdbcTemplate jdbcTemplate;

    public JdbcLikeRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public ProfileLike save(ProfileLike like) {
        jdbcTemplate.update(
                INSERT_SQL,
                like.likerId(),
                like.likedId(),
                like.likedAt()
        );

        return like;
    }

    @Override
    public long countDistinctLikes(String likerId, Instant since) {
        Long count = jdbcTemplate.queryForObject(
                COUNT_DISTINCT_LIKED_SQL,
                Long.class,
                likerId,
                Timestamp.from(since));

        return count != null ? count : 0L;
    }

}
