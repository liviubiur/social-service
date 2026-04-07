package com.liviubiur.socialservice.domain;

import com.liviubiur.socialservice.domain.model.ProfileLike;
import com.liviubiur.socialservice.domain.model.ProfileVisit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class ModelsTest {

    private static final String FIRST_USER_ID = "visitor_id";
    private static final String SECOND_USER_ID = "visited_id";

    @Nested
    class ProfileVisitTest {

        @Test
        @DisplayName("Construct with valid users")
        void validData() {
            Instant now = Instant.now();
            ProfileVisit visit = new ProfileVisit(FIRST_USER_ID, SECOND_USER_ID, now);

            assertThat(visit.visitorId()).isEqualTo(FIRST_USER_ID);
            assertThat(visit.visitedId()).isEqualTo(SECOND_USER_ID);
            assertThat(visit.visitedAt()).isEqualTo(now);
        }

        @Test
        @DisplayName("Self visit should throw")
        void selfVisit() {
            assertThatThrownBy(() -> new ProfileVisit(FIRST_USER_ID, FIRST_USER_ID, Instant.now()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("cannot visit their own profile");
        }

    }

    @Nested
    class ProfileLikeTest {

        @Test
        @DisplayName("Construct with valid user data")
        void validUserData() {
            Instant now = Instant.now();
            ProfileLike like = new ProfileLike(FIRST_USER_ID, SECOND_USER_ID, now);

            assertThat(like.likerId()).isEqualTo(FIRST_USER_ID);
            assertThat(like.likedId()).isEqualTo(SECOND_USER_ID);
            assertThat(like.likedAt()).isEqualTo(now);
        }

    }

}
