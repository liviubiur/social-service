package com.liviubiur.socialservice.infrastructure.persistence.repository;

import com.liviubiur.socialservice.domain.model.ProfileVisit;
import com.liviubiur.socialservice.domain.port.out.VisitRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

@Repository
public class JdbcVisitRepository implements VisitRepository {

    private static final String INSERT_SQL = """
            INSERT INTO profile_visits (visitor_id, visited_id, visited_at) VALUES (?, ?, ?)
            """;

    private static final String COUNT_DISTINCT_VISITED_SQL = """
            SELECT COUNT(DISTINCT visited_id) FROM profile_visits WHERE visitor_id = ? AND visited_at >= ?
            """;

    private static final String SELECT_VISITORS_SQL = """
            SELECT visitor_id, visited_id, visited_at FROM profile_visits WHERE visited_id = ? ORDER BY visited_at DESC
            """;

    private final JdbcTemplate jdbcTemplate;

    public JdbcVisitRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public ProfileVisit save(ProfileVisit visit) {
        jdbcTemplate.update(
                INSERT_SQL,
                visit.visitorId(),
                visit.visitedId(),
                Timestamp.from(visit.visitedAt()));

        return visit;
    }

    @Override
    public List<ProfileVisit> findVisitors(String visitedId) {
        return jdbcTemplate.query(SELECT_VISITORS_SQL, visitRowMapper(), visitedId);
    }

    @Override
    public long countDistinctVisits(String visitorId, Instant since) {
        Long count = jdbcTemplate.queryForObject(
                COUNT_DISTINCT_VISITED_SQL,
                Long.class,
                visitorId,
                Timestamp.from(since));

        return count != null ? count : 0L;
    }

    private RowMapper<ProfileVisit> visitRowMapper() {
        return (rs, rowNum) -> new ProfileVisit(
                rs.getString("visitor_id"),
                rs.getString("visited_id"),
                rs.getTimestamp("visited_at").toInstant()
        );
    }

}
