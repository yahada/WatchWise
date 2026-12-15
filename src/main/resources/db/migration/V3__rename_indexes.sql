ALTER TABLE languages
    RENAME INDEX UKmyc139vxcejowe4q8qm3ca5jn TO uq_languages_code;

ALTER TABLE media
    DROP FOREIGN KEY FKfikucnm40rjoikysyg7f0c99y,
    RENAME INDEX FKfikucnm40rjoikysyg7f0c99y TO idx_media_language_id,
    ADD CONSTRAINT fk_media_language FOREIGN KEY (language_id) REFERENCES languages (id);

ALTER TABLE genres
    DROP FOREIGN KEY FKrpuva2xe3s7qstj50p9hcsavu,
    RENAME INDEX FKrpuva2xe3s7qstj50p9hcsavu TO idx_genres_language_id,
    ADD CONSTRAINT fk_genres_language FOREIGN KEY (language_id) REFERENCES languages (id);

ALTER TABLE persons
    DROP FOREIGN KEY FKjtur144fc1oehdtk2uxc6t4oh,
    RENAME INDEX FKjtur144fc1oehdtk2uxc6t4oh TO idx_persons_language_id,
    ADD CONSTRAINT fk_persons_language FOREIGN KEY (language_id) REFERENCES languages (id);