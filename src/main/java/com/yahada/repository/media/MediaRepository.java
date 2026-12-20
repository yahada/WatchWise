package com.yahada.repository.media;

import com.yahada.entity.enums.MediaType;
import com.yahada.entity.media.Media;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface MediaRepository extends JpaRepository<Media, Long> {
	Optional<Media> findByTmdbIdAndMediaTypeAndLanguageId(Long tmdbId, MediaType mediaType, Long languageId);

	List<Media> findAllByTmdbIdInAndLanguageId(Collection<Long> tmdbIds, Long languageId);

	List<Media> findByTitleContainingIgnoreCaseAndLanguageId(String title, Long languageId);
}
