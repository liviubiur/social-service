package com.liviubiur.socialservice.domain.model;

import com.liviubiur.socialservice.domain.exception.InvalidUserProfileException;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class UserProfile {

    private static final int MIN_AGE = 18;
    private static final int MAX_AGE = 100;
    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_CUSTOM_FIELDS = 20;

    private final String id;
    private final String name;
    private final int age;
    private final boolean fraud;
    private final Instant createdAt;
    private final Map<String, String> customFields;

    private UserProfile(Builder builder) {
        this.id = builder.id;
        this.name = builder.name;
        this.age = builder.age;
        this.fraud = builder.fraud;
        this.createdAt = builder.createdAt;
        this.customFields = Map.copyOf(builder.customFields);
    }

    public static UserProfile create(String name, int age, Map<String, String> customFields) {
        validate(name, age, customFields);
        return new Builder()
                .id(UUID.randomUUID().toString())
                .name(name.trim())
                .age(age)
                .fraud(false)
                .customFields(customFields != null ? customFields : Map.of())
                .createdAt(Instant.now())
                .build();
    }

    public static UserProfile reconstruct(
            String id, String name, int age, boolean fraud,
            Map<String, String> customFields, Instant createdAt
    ) {
        return new Builder()
                .id(id)
                .name(name)
                .age(age)
                .fraud(fraud)
                .customFields(customFields)
                .createdAt(createdAt)
                .build();
    }

    public UserProfile markAsFraud() {
        return new Builder()
                .id(this.id)
                .name(this.name)
                .age(this.age)
                .fraud(true)
                .customFields(new HashMap<>(customFields))
                .createdAt(this.createdAt)
                .build();
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public int getAge() { return age; }
    public boolean isFraud() { return fraud; }
    public Instant getCreatedAt() { return createdAt; }
    public Map<String, String> getCustomFields() { return customFields; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof UserProfile that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "UserProfile{id='" + id + "', name='" + name + "', age=" + age +
                ", fraud=" + fraud + '}';
    }

    private static void validate(String name, int age, Map<String, String> customFields) {
        if (name == null || name.isBlank()) {
            throw new InvalidUserProfileException("Name must not be blank");
        }

        if (name.trim().length() > MAX_NAME_LENGTH) {
            throw new InvalidUserProfileException("Name must not exceed " + MAX_NAME_LENGTH + " characters");
        }


        if (age < MIN_AGE || age > MAX_AGE) {
            throw new InvalidUserProfileException(
                    "Age must be between " + MIN_AGE + " and " + MAX_AGE);
        }

        if (customFields != null && customFields.size() > MAX_CUSTOM_FIELDS) {
            throw new InvalidUserProfileException(
                    "Custom fields must not exceed " + MAX_CUSTOM_FIELDS + " entries");
        }

        if (customFields != null) {
            customFields.forEach((key, value) -> {
                if (key == null || key.isBlank()) {
                    throw new InvalidUserProfileException("Custom field key must not be blank");
                }
                if (value != null && value.length() > 500) {
                    throw new InvalidUserProfileException(
                            "Custom field value for '" + key + "' must not exceed 500 characters");
                }
            });
        }
    }

    public static final class Builder {
        private String id;
        private String name;
        private int age;
        private boolean fraud;
        private Instant createdAt;
        private Map<String, String> customFields = new HashMap<>();

        public Builder id(String id) { this.id = id; return this; }
        public Builder name(String name) { this.name = name; return this; }
        public Builder age(int age) { this.age = age; return this; }
        public Builder fraud(boolean fraud) { this.fraud = fraud; return this; }
        public Builder customFields(Map<String, String> customFields) { this.customFields = customFields; return this;}
        public Builder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }
        public UserProfile build() { return new UserProfile(this); }
    }

}
