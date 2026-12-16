CREATE TABLE languages
(
    id   BIGINT      NOT NULL AUTO_INCREMENT,
    code VARCHAR(10) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY UKmyc139vxcejowe4q8qm3ca5jn (code)
);

CREATE TABLE users
(
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    username      VARCHAR(50)     NOT NULL,
    email         VARCHAR(255)    NOT NULL,
    password_hash VARCHAR(255)    NOT NULL,
    role          VARCHAR(20)     NOT NULL DEFAULT 'USER',
    created_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY username (username),
    UNIQUE KEY email (email)
);

CREATE TABLE user_settings
(
    user_id     BIGINT UNSIGNED NOT NULL,
    language_id BIGINT UNSIGNED DEFAULT '1',
    PRIMARY KEY (user_id),
    KEY language_id (language_id),
    CONSTRAINT user_settings_ibfk_1 FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE media
(
    id                         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    tmdb_id                    BIGINT UNSIGNED NOT NULL,
    media_type                 VARCHAR(10)     NOT NULL DEFAULT 'movie',
    title                      VARCHAR(255)    NOT NULL,
    original_title             VARCHAR(255)             DEFAULT NULL,
    overview                   TEXT,
    poster_path                VARCHAR(255)             DEFAULT NULL,
    vote_average               DOUBLE                   DEFAULT NULL,
    runtime                    INT                      DEFAULT NULL,
    release_date               DATE                     DEFAULT NULL,
    number_of_seasons          INT                      DEFAULT NULL,
    number_of_episodes         INT                      DEFAULT NULL,
    first_air_date             DATE                     DEFAULT NULL,
    created_at                 DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                 DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    credits_fetched_at         DATETIME                 DEFAULT NULL,
    recommendations_fetched_at DATETIME                 DEFAULT NULL,
    similar_fetched_at         DATETIME                 DEFAULT NULL,
    language_id                BIGINT                   DEFAULT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_media_tmdb_type_language_id (tmdb_id, media_type, language_id),
    UNIQUE KEY uq_media_tmdb_type_language (tmdb_id, media_type, language_id),
    KEY FKfikucnm40rjoikysyg7f0c99y (language_id),
    CONSTRAINT FKfikucnm40rjoikysyg7f0c99y FOREIGN KEY (language_id) REFERENCES languages (id)
);

CREATE TABLE genres
(
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    name        VARCHAR(100)    NOT NULL,
    tmdb_id     BIGINT UNSIGNED NOT NULL,
    language_id BIGINT DEFAULT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_genre_tmdb_language_id (tmdb_id, language_id),
    UNIQUE KEY uq_genre_tmdb_language (tmdb_id, language_id),
    KEY FKrpuva2xe3s7qstj50p9hcsavu (language_id),
    CONSTRAINT FKrpuva2xe3s7qstj50p9hcsavu FOREIGN KEY (language_id) REFERENCES languages (id)
);

CREATE TABLE persons
(
    id             BIGINT          NOT NULL AUTO_INCREMENT,
    tmdb_id        BIGINT UNSIGNED NOT NULL,
    name           VARCHAR(255)    NOT NULL,
    birthday       DATE         DEFAULT NULL,
    deathday       DATE         DEFAULT NULL,
    place_of_birth VARCHAR(255) DEFAULT NULL,
    biography      TEXT,
    profile_path   VARCHAR(255) DEFAULT NULL,
    language_id    BIGINT       DEFAULT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_person_tmdb_language (tmdb_id, language_id),
    KEY FKjtur144fc1oehdtk2uxc6t4oh (language_id),
    CONSTRAINT FKjtur144fc1oehdtk2uxc6t4oh FOREIGN KEY (language_id) REFERENCES languages (id)
);

CREATE TABLE media_credits
(
    id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    media_id       BIGINT UNSIGNED NOT NULL,
    character_name VARCHAR(255) DEFAULT NULL,
    job            VARCHAR(255) DEFAULT NULL,
    credit_type    VARCHAR(10)     NOT NULL,
    credit_order   INT          DEFAULT NULL,
    person_id      BIGINT          NOT NULL,
    PRIMARY KEY (id),
    KEY idx_media_credits_media_order (media_id, credit_type, credit_order),
    KEY idx_media_credits_person (person_id),
    CONSTRAINT fk_media_credits_person FOREIGN KEY (person_id) REFERENCES persons (id),
    CONSTRAINT media_credits_ibfk_1 FOREIGN KEY (media_id) REFERENCES media (id) ON DELETE CASCADE
);

CREATE TABLE media_genres
(
    id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    media_id BIGINT UNSIGNED NOT NULL,
    genre_id BIGINT UNSIGNED NOT NULL,
    PRIMARY KEY (id),
    KEY media_id (media_id),
    KEY genre_id (genre_id),
    CONSTRAINT media_genres_ibfk_1 FOREIGN KEY (media_id) REFERENCES media (id),
    CONSTRAINT media_genres_ibfk_2 FOREIGN KEY (genre_id) REFERENCES genres (id)
);

CREATE TABLE media_relations
(
    id                 BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    media_id           BIGINT UNSIGNED NOT NULL,
    related_tmdb_id    BIGINT UNSIGNED NOT NULL,
    related_media_type VARCHAR(10)     NOT NULL,
    title              VARCHAR(255)    NOT NULL,
    poster_path        VARCHAR(255) DEFAULT NULL,
    vote_average       DOUBLE       DEFAULT NULL,
    relation_type      VARCHAR(20)     NOT NULL,
    position           INT             NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY media_id (media_id, related_tmdb_id, related_media_type, relation_type),
    KEY idx_media_relations_media_type (media_id, relation_type, position),
    CONSTRAINT media_relations_ibfk_1 FOREIGN KEY (media_id) REFERENCES media (id) ON DELETE CASCADE
)