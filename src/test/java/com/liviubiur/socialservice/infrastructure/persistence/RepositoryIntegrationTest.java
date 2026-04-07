package com.liviubiur.socialservice.infrastructure.persistence;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.liviubiur.socialservice.SocialServiceApplication;
import com.liviubiur.socialservice.domain.model.ProfileLike;
import com.liviubiur.socialservice.domain.model.ProfileVisit;
import com.liviubiur.socialservice.domain.model.UserProfile;
import com.liviubiur.socialservice.infrastructure.persistence.repository.JdbcLikeRepository;
import com.liviubiur.socialservice.infrastructure.persistence.repository.JdbcUserProfileRepository;
import com.liviubiur.socialservice.infrastructure.persistence.repository.JdbcVisitRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@ContextConfiguration(classes = SocialServiceApplication.class)
@Import({JdbcUserProfileRepository.class, JdbcVisitRepository.class, JdbcLikeRepository.class, ObjectMapper.class})
@ActiveProfiles("test")
public class RepositoryIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private JdbcUserProfileRepository userProfileRepository;

    @Autowired
    private JdbcVisitRepository visitRepository;

    @Autowired
    private JdbcLikeRepository likeRepository;

    private UserProfile alice;
    private UserProfile john;

    @BeforeEach
    void setup() {
        jdbcTemplate.execute("DELETE FROM profile_likes");
        jdbcTemplate.execute("DELETE FROM profile_visits");
        jdbcTemplate.execute("DELETE FROM user_profiles");

        alice = userProfileRepository.save(
                UserProfile.create("Alice", 30, Map.of("city", "Berlin")));
        john = userProfileRepository.save(UserProfile.create("John", 35, Map.of()));
    }

    @Nested
    public class UserProfileTest {

        @Test
        @DisplayName("Find by id should return all fields")
        void findById() {
            Optional<UserProfile> found = userProfileRepository.find(alice.getId());

            assertThat(found).isPresent();
            UserProfile entity = found.get();
            assertThat(entity.getName()).isEqualTo(alice.getName());
            assertThat(entity.getAge()).isEqualTo(30);
            assertThat(entity.getCustomFields()).containsEntry("city", "Berlin");
            assertThat(entity.isFraud()).isFalse();
        }

        @Test
        @DisplayName("Should return nothing when the profile doesn't exist")
        void userNotFound() {
            assertThat(userProfileRepository.find("random")).isEmpty();
        }

        @Test
        @DisplayName("Mark as fraud should update fraud flag")
        void markAsFraud() {
            userProfileRepository.markAsFraud(alice.getId());

            UserProfile updated = userProfileRepository.find(alice.getId()).orElseThrow();
            assertThat(updated.isFraud()).isTrue();
        }

        @Test
        @DisplayName("Should insert all profiles in one batch")
        void saveAllBatch() {
            List<UserProfile> batch = List.of(
                    UserProfile.create("Bob", 28, null),
                    UserProfile.create("Diana", 42, Map.of("role", "admin")),
                    UserProfile.create("Beatrice", 55, null));

            List<UserProfile> saved = userProfileRepository.saveAll(batch);

            assertThat(saved).hasSize(3);
            saved.forEach(p -> assertThat(userProfileRepository.find(p.getId())).isPresent());
        }

    }

    @Nested
    public class VisitTest {

        @Test
        @DisplayName("Should return most recent first")
        void mostVisitFirst() {
            Instant t1 = Instant.now().minusSeconds(120);
            Instant t2 = Instant.now().minusSeconds(60);
            Instant t3 = Instant.now();

            visitRepository.save(new ProfileVisit(alice.getId(), john.getId(), t1));

            UserProfile charlie = userProfileRepository.save(UserProfile.create("Charlie", 22, null));
            visitRepository.save(new ProfileVisit(charlie.getId(), john.getId(), t2));

            UserProfile diana = userProfileRepository.save(UserProfile.create("Diana", 27, null));
            visitRepository.save(new ProfileVisit(diana.getId(), john.getId(), t3));

            List<ProfileVisit> visitors = visitRepository.findVisitors(john.getId());

            assertThat(visitors).hasSize(3);
            assertThat(visitors.get(0).visitorId()).isEqualTo(diana.getId());
            assertThat(visitors.get(1).visitorId()).isEqualTo(charlie.getId());
            assertThat(visitors.get(2).visitorId()).isEqualTo(alice.getId());
        }

        @Test
        @DisplayName("Should count only distinct visits")
        void distinctVisits() {
            Instant window = Instant.now().minusSeconds(300);
            visitRepository.save(new ProfileVisit(alice.getId(), john.getId(), Instant.now().minusSeconds(10)));
            visitRepository.save(new ProfileVisit(alice.getId(), john.getId(), Instant.now().minusSeconds(5)));

            UserProfile charlie = userProfileRepository.save(UserProfile.create("Charlie", 22, null));
            visitRepository.save(new ProfileVisit(alice.getId(), charlie.getId(), Instant.now()));

            long count = visitRepository.countDistinctVisits(alice.getId(), window);

            assertThat(count).isEqualTo(2L);
        }

        @Test
        @DisplayName("Should exclude visits before the passed interval")
        void intervalVisits() {
            Instant window = Instant.now().minusSeconds(60);
            visitRepository.save(new ProfileVisit(alice.getId(), john.getId(), Instant.now().minusSeconds(120))); // before window
            visitRepository.save(new ProfileVisit(alice.getId(), john.getId(), Instant.now())); // inside window

            long count = visitRepository.countDistinctVisits(alice.getId(), window);

            assertThat(count).isEqualTo(1L);
        }

    }

    @Nested
    public class LikeTest {

        @Test
        @DisplayName("Save like")
        void persistLike() {
            ProfileLike like = likeRepository.save(ProfileLike.of(alice.getId(), john.getId()));

            assertThat(like.likerId()).isEqualTo(alice.getId());
            assertThat(like.likedId()).isEqualTo(john.getId());
        }

        @Test
        @DisplayName("Should count only within the passed interval")
        void countLikes() {
            Instant window = Instant.now().minusSeconds(60);
            likeRepository.save(new ProfileLike(alice.getId(), john.getId(), Instant.now()));

            UserProfile charlie = userProfileRepository.save(UserProfile.create("Charlie", 22, null));
            likeRepository.save(new ProfileLike(alice.getId(), charlie.getId(), Instant.now().minusSeconds(120))); // outside window

            long count = likeRepository.countDistinctLikes(alice.getId(), window);

            assertThat(count).isEqualTo(1L);
        }

    }

}
