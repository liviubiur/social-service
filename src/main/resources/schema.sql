CREATE TABLE IF NOT EXISTS user_profiles
(
    id UUID NOT NULL,
    name VARCHAR(100) NOT NULL,
    age INT NOT NULL,
    custom_fields JSONB NULL,
    is_fraud BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT pk_user_profiles PRIMARY KEY (id)
);
CREATE INDEX IF NOT EXISTS idx_user_profiles_fraud ON user_profiles(is_fraud);

CREATE TABLE IF NOT EXISTS profile_visits
(
    id BIGSERIAL NOT NULL,
    visitor_id UUID NOT NULL,
    visited_id UUID NOT NULL,
    visited_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT pk_profile_visits PRIMARY KEY (id),
    CONSTRAINT fk_visits_visitor FOREIGN KEY (visitor_id) REFERENCES user_profiles (id),
    CONSTRAINT fk_visits_visited FOREIGN KEY (visited_id) REFERENCES user_profiles (id)

);
CREATE INDEX IF NOT EXISTS idx_visits_visited_at ON profile_visits (visited_id, visited_at DESC);
CREATE INDEX IF NOT EXISTS idx_visits_visitor_at ON profile_visits (visitor_id, visited_at);

CREATE TABLE IF NOT EXISTS profile_likes
(
    id BIGSERIAL NOT NULL,
    liker_id UUID NOT NULL,
    liked_id UUID NOT NULL,
    liked_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT pk_profile_likes PRIMARY KEY (id),
    CONSTRAINT uk_likes_pair UNIQUE (liker_id, liked_id),
    CONSTRAINT fk_likes_liker FOREIGN KEY (liker_id) REFERENCES user_profiles (id),
    CONSTRAINT fk_likes_liked FOREIGN KEY (liked_id) REFERENCES user_profiles (id)
);
CREATE INDEX IF NOT EXISTS idx_likes_liker_at ON profile_likes (liker_id, liked_at);
