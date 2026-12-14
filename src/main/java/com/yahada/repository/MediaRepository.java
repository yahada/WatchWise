package com.yahada.repository;

import com.yahada.entity.media.Media;
import com.yahada.entity.enums.MediaType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MediaRepository extends JpaRepository<Media, Long> {
	Optional<Media> findByTmdbIdAndMediaTypeAndLanguageId(Long tmdbId, MediaType mediaType, Long languageId);

	List<Media> findByTitleContainingIgnoreCaseAndLanguageId(String title, Long languageId);
}
