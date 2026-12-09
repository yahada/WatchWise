package com.yahada.repoitory;

import com.yahada.entity.Media;
import com.yahada.entity.MediaType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MediaRepository extends JpaRepository<Media, Long> {

	Optional<Media> findByTmdbIdAndMediaType(Long tmdbId, MediaType mediaType);

	boolean existsByTmdbId(Long tmdbId);
	boolean existsByTmdbIdAndMediaType(Long tmdbId, MediaType mediaType);


	List<Media> findByTitleContainingIgnoreCase(String title);

	List<Media> findByMediaType(MediaType mediaType);

	List<Media> findByTitleContainingIgnoreCaseAndMediaType(String title, MediaType mediaType);
}
