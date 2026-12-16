CREATE TABLE media_images
(
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    tmdb_id    BIGINT UNSIGNED NOT NULL,
    media_type VARCHAR(10)     NOT NULL DEFAULT 'movie',
    image_type VARCHAR(15)     NOT NULL DEFAULT 'backdrops',
    path       varchar(100)    NOT NULL,
    width      INT             NOT NULL,
    height     INT             NOT NULL,
    created_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE person_images
(
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    tmdb_id    BIGINT UNSIGNED NOT NULL,
    path       varchar(100)    NOT NULL,
    width      INT             NOT NULL,
    height     INT             NOT NULL,
    created_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP
);


