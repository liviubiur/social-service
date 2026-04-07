package com.liviubiur.socialservice.infrastructure.persistence.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.liviubiur.socialservice.domain.model.UserProfile;
import com.liviubiur.socialservice.domain.port.out.UserProfileRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class JdbcUserProfileRepository implements UserProfileRepository {

    private static final String INSERT_SQL = """
            INSERT INTO user_profiles (id, name, age, is_fraud, custom_fields, created_at)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

    private static final String GET_BY_ID_SQL = """
            SELECT id, name, age, is_fraud, custom_fields, created_at
            FROM user_profiles WHERE id = ?
            """;

    private static final String UPDATE_FRAUD_SQL = """
            UPDATE user_profiles SET is_fraud = TRUE WHERE id = ?
            """;

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public JdbcUserProfileRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public UserProfile save(UserProfile userProfile) {
        jdbcTemplate.update(
                INSERT_SQL,
                userProfile.getId(),
                userProfile.getName(),
                userProfile.getAge(),
                userProfile.isFraud(),
                serializeCustomFields(userProfile.getCustomFields()),
                Timestamp.from(userProfile.getCreatedAt())
        );
        return userProfile;
    }

    @Override
    public Optional<UserProfile> find(String id) {
        List<UserProfile> results = jdbcTemplate.query(GET_BY_ID_SQL, userProfileRowMapper(), id);

        return results.stream().findFirst();
    }

    @Override
    public void markAsFraud(String userId) {
        jdbcTemplate.update(UPDATE_FRAUD_SQL, userId);
    }

    @Override
    public List<UserProfile> saveAll(List<UserProfile> users) {
        jdbcTemplate.batchUpdate(INSERT_SQL, users, users.size(), (ps, profile) -> {
            ps.setString(1, profile.getId());
            ps.setString(2, profile.getName());
            ps.setInt(3, profile.getAge());
            ps.setBoolean(4, profile.isFraud());
            ps.setString(5, serializeCustomFields(profile.getCustomFields()));
            ps.setTimestamp(6, Timestamp.from(profile.getCreatedAt()));
        });

        return users;
    }

    private RowMapper<UserProfile> userProfileRowMapper() {
        return (rs, rowNum) -> UserProfile.reconstruct(
                rs.getString("id"),
                rs.getString("name"),
                rs.getInt("age"),
                rs.getBoolean("is_fraud"),
                deserializeCustomFields(rs.getString("custom_fields")),
                rs.getTimestamp("created_at").toInstant()
        );
    }

    private Map<String, String> deserializeCustomFields(String json) {
        if (json == null || json.isBlank()) return Map.of();
        try {
            // Detect double-encoded JSON (H2 case)
            if (json.startsWith("\"")) {
                String inner = objectMapper.readValue(json, String.class);
                return objectMapper.readValue(inner, new TypeReference<>() {});
            }

            // Normal PostgreSQL case
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to deserialize 'customFields'", ex);
        }
    }

    private String serializeCustomFields(Map<String, String> fields) {
        if (fields == null || fields.isEmpty()) return null;

        try {
            return objectMapper.writeValueAsString(fields);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize custom fields", ex);
        }
    }

}
