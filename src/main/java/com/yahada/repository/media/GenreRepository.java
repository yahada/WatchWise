package com.yahada.repository.media;

import com.yahada.entity.media.Genre;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface GenreRepository extends JpaRepository<Genre, Long> {
	Optional<Genre> findByTmdbIdAndLanguageId(Long tmdbId, Long languageId);
}