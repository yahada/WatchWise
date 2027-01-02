CREATE TABLE user_media_preferences
(
    user_id    BIGINT UNSIGNED NOT NULL,
    media_type VARCHAR(10)     NOT NULL,
    tmdb_id    BIGINT UNSIGNED NOT NULL,
    preference VARCHAR(20)     NOT NULL,

    PRIMARY KEY (user_id, media_type, tmdb_id),
    KEY idx_user_media_preferences_list (user_id, preference),
    CONSTRAINT fk_user_media_preferences_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);
