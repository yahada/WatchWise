ALTER TABLE media_images ADD COLUMN language_id BIGINT NOT NULL;

ALTER TABLE media_images
    ADD CONSTRAINT UNIQUE KEY(tmdb_id, media_type, language_id, image_type, path);

ALTER TABLE person_images
    ADD CONSTRAINT UNIQUE KEY(tmdb_id, path);

