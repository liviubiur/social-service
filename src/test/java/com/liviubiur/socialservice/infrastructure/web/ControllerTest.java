package com.liviubiur.socialservice.infrastructure.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.liviubiur.socialservice.domain.exception.FraudUserException;
import com.liviubiur.socialservice.domain.exception.UserNotFoundException;
import com.liviubiur.socialservice.domain.model.ProfileLike;
import com.liviubiur.socialservice.domain.model.ProfileVisit;
import com.liviubiur.socialservice.domain.model.UserProfile;
import com.liviubiur.socialservice.domain.port.in.LikeInputPort;
import com.liviubiur.socialservice.domain.port.in.UserProfileInputPort;
import com.liviubiur.socialservice.domain.port.in.VisitInputPort;
import com.liviubiur.socialservice.infrastructure.config.ApplicationConfig;
import com.liviubiur.socialservice.infrastructure.web.controller.GlobalExceptionHandler;
import com.liviubiur.socialservice.infrastructure.web.controller.LikeController;
import com.liviubiur.socialservice.infrastructure.web.controller.UserProfileController;
import com.liviubiur.socialservice.infrastructure.web.controller.VisitController;
import com.liviubiur.socialservice.infrastructure.web.mapper.LikeMapper;
import com.liviubiur.socialservice.infrastructure.web.mapper.UserProfileMapper;
import com.liviubiur.socialservice.infrastructure.web.mapper.VisitMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        UserProfileController.class,
        VisitController.class,
        LikeController.class,
        GlobalExceptionHandler.class
})
@Import({UserProfileMapper.class, VisitMapper.class, LikeMapper.class, ApplicationConfig.class})
public class ControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserProfileInputPort userProfileInputPort;

    @MockitoBean
    private VisitInputPort visitInputPort;

    @MockitoBean
    private LikeInputPort likeInputPort;

    @Nested
    public class CreateUser {

        private static final String ALICE = "Alice";
        private static final String USERS_PATH = "/api/v1/users";

        @Test
        @DisplayName("Should return 201 and the expected Body Response")
        void validData() throws Exception {
            UserProfile profile = UserProfile.create(ALICE, 30, Map.of("city", "Berlin"));
            when(userProfileInputPort.createUser(ALICE, 30, Map.of("city", "Berlin")))
                    .thenReturn(profile);

            mockMvc.perform(post(USERS_PATH)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                {"name": "Alice", "age":30, "customFields": {"city":"Berlin"}}
                                """))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.name").value(ALICE))
                    .andExpect(jsonPath("$.age").value(30))
                    .andExpect(jsonPath("$.fraud").value(false));
        }

        @Test
        @DisplayName("Should return 400 for invalid age")
        void invalidAge() throws Exception {
            mockMvc.perform(post(USERS_PATH)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                {"name": "Young", "age": 10}
                                """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
        }

        @Test
        @DisplayName("Should return 400 then the Body Request contains a blank name")
        void blankName() throws Exception {
            mockMvc.perform(post(USERS_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {"name": "  ", "age": 25}
                            """))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Bulk create users request should return 201")
        void bulkRequest() throws Exception {
            List<UserProfile> profiles = List.of(
                    UserProfile.create(ALICE, 30, null),
                    UserProfile.create("Bob", 25, null)
            );
            when(userProfileInputPort.bulkCreateUsers(anyList())).thenReturn(profiles);

            mockMvc.perform(post("/api/v1/users/bulk")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                {"users":[
                                    {"name": "Alice", "age": 30},
                                    {"name": "Bob", "age": 25}
                                ]}
                                """))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.length()").value(2));
        }

    }

    @Nested
    public class VisitTest {

        private static final String VISITOR_ID = "visitor_id";
        private static final String VISITED_ID = "visited_id";

        private static final String VISIT_PATH = "/user/visit";

        @Test
        @DisplayName("Should return 201 and Body Request when a user visit another profile")
        void postVisit() throws Exception {
            ProfileVisit visit = new ProfileVisit(VISITOR_ID, VISITED_ID, Instant.now());
            when(visitInputPort.recordVisit(VISITOR_ID, VISITED_ID)).thenReturn(visit);

            mockMvc.perform(post(VISIT_PATH)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                {"visitorId": "visitor_id", "visitedId": "visited_id"}
                                """))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.visitorId").value(VISITOR_ID))
                    .andExpect(jsonPath("$.visitedId").value(VISITED_ID))
                    .andExpect(jsonPath("$.visitedAt").isNotEmpty());
        }

        @Test
        @DisplayName("Should return 400 when missing visitorId")
        void missingVisitor() throws Exception {
            mockMvc.perform(post(VISIT_PATH)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                {"visitedId": "visited_id"}
                                """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
        }

        @Test
        @DisplayName("Should return 404 when visitor doesn't exist")
        void visitorNotFound() throws Exception {
            String unknown = "unknown";

            when(visitInputPort.recordVisit(unknown, VISITED_ID))
                    .thenThrow(new UserNotFoundException(unknown));

            mockMvc.perform(post(VISIT_PATH)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                {"visitorId": "unknown", "visitedId": "visited_id"}
                                """))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("User not found: unknown"));

        }

        @Test
        @DisplayName("Should return 403 when visitor is fraud flagged")
        void fraudVisitor() throws Exception {
            when(visitInputPort.recordVisit(VISITOR_ID, VISITED_ID))
                    .thenThrow(new FraudUserException("fraud-user"));

            mockMvc.perform(post(VISIT_PATH)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                {"visitorId": "visitor_id", "visitedId": "visited_id"}
                                """))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.status").value(403));
        }

        @Test
        @DisplayName("GET visitors should return a sorted list")
        void sortedVisitors() throws Exception {
            ProfileVisit v1 = new ProfileVisit("first-user", "second-user", Instant.now().minusSeconds(60));
            ProfileVisit v2 = new ProfileVisit("third-user", "second-user", Instant.now());
            when(visitInputPort.getVisitorsOf("second-user")).thenReturn(List.of(v2, v1));

            mockMvc.perform(get("/user/second-user/visitors"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.userId").value("second-user"))
                    .andExpect(jsonPath("$.totalVisitors").value(2))
                    .andExpect(jsonPath("$.visitors[0].visitorId").value("third-user"))
                    .andExpect(jsonPath("$.visitors[1].visitorId").value("first-user"));
        }

        @Test
        @DisplayName("Getting visitors of an user that doesn't exist should return 404")
        void userNotFound() throws Exception {
            String unknown = "unknown";

            when(visitInputPort.getVisitorsOf(unknown))
                    .thenThrow(new UserNotFoundException(unknown));

            mockMvc.perform(get("/user/unknown/visitors"))
                    .andExpect(status().isNotFound());
        }

    }

    @Nested
    public class LikeTest {

        private static final String LIKER_ID = "liker_id";
        private static final String LIKED_ID = "liked_id";

        private static final String LIKE_PATH = "/user/like";

        @Test
        @DisplayName("Should return 201 and Body request")
        void validRequest() throws Exception {
            ProfileLike like = new ProfileLike(LIKER_ID, LIKED_ID, Instant.now());
            when(likeInputPort.recordLike(LIKER_ID, LIKED_ID)).thenReturn(like);

            mockMvc.perform(post(LIKE_PATH)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                {"likerId": "liker_id", "likedId": "liked_id"}
                                """))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.likerId").value(LIKER_ID))
                    .andExpect(jsonPath("$.likedId").value(LIKED_ID))
                    .andExpect(jsonPath("$.likedAt").isNotEmpty());
        }

        @Test
        @DisplayName("Missing likedId should return 400")
        void noLikedId() throws Exception {
            mockMvc.perform(post(LIKE_PATH)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                {"likerId": "liked_id"}
                                """))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("When liker profile is fraud should return 403")
        void likerFraud() throws Exception {
            when(likeInputPort.recordLike("fraud-user", "liked_id"))
                    .thenThrow(new FraudUserException("fraud-user"));

            mockMvc.perform(post(LIKE_PATH)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                {"likerId": "fraud-user", "likedId":"liked_id"}
                                """))
                    .andExpect(status().isForbidden());
        }

    }

}
