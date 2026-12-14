package com.yahada.repository;

import com.yahada.entity.enums.MediaType;
import com.yahada.entity.media.Media;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
class MediaRepositoryTest {
	@Autowired
	private MediaRepository mediaRepository;

	@Autowired
	private TestEntityManager entityManager;

	@Test
	void findsMediaByTmdbIdAndMediaTypeIndependently() {
		Media movie = createMedia(42L, MediaType.MOVIE, "Example movie");
		Media tvShow = createMedia(42L, MediaType.TV, "Example series");
		mediaRepository.save(movie);
		mediaRepository.save(tvShow);
		entityManager.flush();
		entityManager.clear();

		Media foundMovie = mediaRepository.findByTmdbIdAndMediaType(42L, MediaType.MOVIE).orElseThrow();
		Media foundTvShow = mediaRepository.findByTmdbIdAndMediaType(42L, MediaType.TV).orElseThrow();

		assertEquals(movie.getId(), foundMovie.getId());
		assertEquals(tvShow.getId(), foundTvShow.getId());
	}

	@Test
	void returnsEmptyWhenTmdbIdAndMediaTypeDoNotMatch() {
		mediaRepository.saveAndFlush(createMedia(42L, MediaType.MOVIE, "Example movie"));
		entityManager.clear();

		assertTrue(mediaRepository.findByTmdbIdAndMediaType(99L, MediaType.MOVIE).isEmpty());
		assertTrue(mediaRepository.findByTmdbIdAndMediaType(42L, MediaType.TV).isEmpty());
	}

	@Test
	void findsTitlesByCaseInsensitiveSubstringAndExcludesNonMatches() {
		Media firstMatch = createMedia(1L, MediaType.MOVIE, "A Quiet Place");
		Media secondMatch = createMedia(2L, MediaType.TV, "quiet moments");
		mediaRepository.save(firstMatch);
		mediaRepository.save(secondMatch);
		mediaRepository.save(createMedia(3L, MediaType.MOVIE, "Unrelated title"));
		entityManager.flush();
		entityManager.clear();

		Set<Long> foundIds = mediaRepository.findByTitleContainingIgnoreCase("QUIET")
			                     .stream()
			                     .map(Media::getId)
			                     .collect(Collectors.toSet());

		assertEquals(Set.of(firstMatch.getId(), secondMatch.getId()), foundIds);
	}

	@Test
	void returnsEmptyWhenNoTitleContainsSearchTerm() {
		mediaRepository.saveAndFlush(createMedia(1L, MediaType.MOVIE, "Existing title"));
		entityManager.clear();

		assertTrue(mediaRepository.findByTitleContainingIgnoreCase("missing").isEmpty());
	}

	private static Media createMedia(Long tmdbId, MediaType mediaType, String title) {
		return Media.builder()
			       .tmdbId(tmdbId)
			       .mediaType(mediaType)
			       .title(title)
			       .build();
	}
}