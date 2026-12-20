CREATE TABLE person_credits
(
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    person_id      BIGINT       NOT NULL,
    media_tmdb_id  BIGINT       NOT NULL,
    media_type     VARCHAR(10)  NOT NULL,
    title          VARCHAR(255) NOT NULL,
    poster_path    VARCHAR(255),
    credit_type    VARCHAR(10)  NOT NULL,
    character_name VARCHAR(255),
    job            VARCHAR(255),
    PRIMARY KEY (id),
    KEY idx_person_credits_person (person_id),
    CONSTRAINT fk_person_credits_person FOREIGN KEY (person_id) REFERENCES persons (id)
);

ALTER TABLE person_credits
    RENAME COLUMN media_tmdb_id to media_id;
