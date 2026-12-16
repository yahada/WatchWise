INSERT INTO languages (code)
VALUES ('en-US')
ON DUPLICATE KEY UPDATE code = 'en-US';

SET @default_language_id = (SELECT id
                            FROM languages
                            WHERE code = 'en-US');

UPDATE user_settings
SET language_id = @default_language_id
WHERE language_id IS NULL;

UPDATE media
SET language_id = @default_language_id
WHERE language_id IS NULL;

UPDATE genres
SET language_id = @default_language_id
WHERE language_id IS NULL;

UPDATE persons
SET language_id = @default_language_id
WHERE language_id IS NULL;

ALTER TABLE user_settings
    MODIFY COLUMN language_id BIGINT NOT NULL,
    ADD CONSTRAINT fk_user_settings_language FOREIGN KEY (language_id) REFERENCES languages (id);

ALTER TABLE media
    MODIFY COLUMN language_id BIGINT NOT NULL,
    DROP INDEX uq_media_tmdb_type_language_id;

ALTER TABLE genres
    MODIFY COLUMN language_id BIGINT NOT NULL,
    DROP INDEX uq_genre_tmdb_language_id;

ALTER TABLE persons
    MODIFY COLUMN language_id BIGINT NOT NULL;