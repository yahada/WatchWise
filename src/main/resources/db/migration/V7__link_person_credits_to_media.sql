ALTER TABLE media
    ADD COLUMN details_fetched_at DATETIME DEFAULT NULL;

ALTER TABLE person_credits
    MODIFY COLUMN media_id BIGINT UNSIGNED NOT NULL,
    DROP COLUMN media_type,
    DROP COLUMN title,
    DROP COLUMN poster_path,
    ADD CONSTRAINT fk_person_credits_media FOREIGN KEY (media_id) REFERENCES media (id);
