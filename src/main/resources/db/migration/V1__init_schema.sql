CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'USER',
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_users_username ON users(username);

CREATE TABLE genres (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tmdb_id INTEGER NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL
);

CREATE TABLE media (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tmdb_id INTEGER NOT NULL UNIQUE,
    media_type VARCHAR(10) NOT NULL DEFAULT 'movie',
    title VARCHAR(255) NOT NULL,
    origin_title VARCHAR(255),
    overview TEXT,
    poster_path VARCHAR(255),
    vote_average DOUBLE PRECISION,

    runtime INTEGER,
    release_date DATE,

    number_of_seasons INTEGER,
    number_of_episodes INTEGER,
    first_air_date DATE,

    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_media_tmdb_id ON media(tmdb_id);

CREATE TABLE media_genres (
    media_id UUID NOT NULL REFERENCES media(id) ON DELETE CASCADE,
    genre_id UUID NOT NULL REFERENCES genres(id) ON DELETE cascade,
    PRIMARY KEY (media_id, genre_id)
);