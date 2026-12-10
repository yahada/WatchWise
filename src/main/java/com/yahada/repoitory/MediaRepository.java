package com.yahada.repoitory;

import com.yahada.entity.Media;
import com.yahada.entity.MediaType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MediaRepository extends JpaRepository<Media, Long> {
	Optional<Media> findByTmdbIdAndMediaType(Long tmdbId, MediaType mediaType);
	List<Media> findByTitleContainingIgnoreCase(String title);
}
