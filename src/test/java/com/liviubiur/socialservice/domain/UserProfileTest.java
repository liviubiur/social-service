package com.liviubiur.socialservice.domain;

import com.liviubiur.socialservice.domain.exception.InvalidUserProfileException;
import com.liviubiur.socialservice.domain.model.UserProfile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class UserProfileTest {

    @Test
    @DisplayName("Build User Profile with valid data")
    void validData() {
        String name = "Alice";
        Map<String, String> customFields = Map.of("city", "Berlin");

        UserProfile profile = UserProfile.create(name, 30, customFields);

        assertThat(profile.getId()).isNotBlank();
        assertThat(profile.getName()).isEqualTo(name);
        assertThat(profile.getAge()).isEqualTo(30);
        assertThat(profile.getCustomFields()).isEqualTo(customFields);
        assertThat(profile.isFraud()).isFalse();
        assertThat(profile.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("Blank name should throw")
    void blankName() {
        assertThatThrownBy(() -> UserProfile.create("  ", 35, null))
                .isInstanceOf(InvalidUserProfileException.class)
                .hasMessageContaining("Name must not be blank");
    }

    @Test
    @DisplayName("Null name should throw")
    void nullName() {
        assertThatThrownBy(() -> UserProfile.create(null, 40, null))
                .isInstanceOf(InvalidUserProfileException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {17, 0, -1, 110})
    @DisplayName("Should throw with invalid age")
    void invalidAge(int age) {
        assertThatThrownBy(() -> UserProfile.create("Alice", age, null))
                .isInstanceOf(InvalidUserProfileException.class)
                .hasMessageContaining("Age must be between");
    }

    @ParameterizedTest
    @ValueSource(ints = {18, 40, 100})
    @DisplayName("Creation succeed with valid boundary age")
    void validAge(int age) {
        assertThat(UserProfile.create("Alice", age, null).getAge()).isEqualTo(age);
    }

    @Test
    @DisplayName("Should throw when name exceed max length")
    void nameLength() {
        String longName = "a".repeat(101);
        assertThatThrownBy(() -> UserProfile.create(longName, 25, null))
                .isInstanceOf(InvalidUserProfileException.class)
                .hasMessageContaining("100 characters");
    }

    @Test
    @DisplayName("Should throw when customFields has too many entries")
    void tooManyCustomFields() {
        Map<String, String> fields = new HashMap<>();
        for (int i = 0; i <= 20; i++) fields.put("key" + i, "value");

        assertThatThrownBy(() -> UserProfile.create("Alice", 25, fields))
                .isInstanceOf(InvalidUserProfileException.class)
                .hasMessageContaining("Custom fields must not exceed");
    }

    @Test
    @DisplayName("Mark as fraud should return new fraud flagged instance")
    void fraudInstance() {
        UserProfile original = UserProfile.create("Alice", 30, null);
        UserProfile fraudProfile = original.markAsFraud();

        assertThat(original.isFraud()).isFalse();
        assertThat(fraudProfile.isFraud()).isTrue();
        assertThat(fraudProfile.getId()).isEqualTo(original.getId());
    }

}
