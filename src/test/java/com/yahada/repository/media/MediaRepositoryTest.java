package com.yahada.repository.media;

import com.yahada.entity.enums.MediaType;
import com.yahada.entity.media.Media;
import com.yahada.entity.user.Language;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest(properties = {
	"spring.flyway.enabled=false",
	"spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
class MediaRepositoryTest {
	@Autowired
	private MediaRepository mediaRepository;

	@Autowired
	private TestEntityManager entityManager;

	@Test
	void findsMediaByTmdbIdAndMediaTypeIndependently() {
		Language english = saveLanguage("en-US");
		Language russian = saveLanguage("ru-RU");
		Media movie = createMedia(42L, MediaType.MOVIE, "Example movie", english);
		Media translatedMovie = createMedia(42L, MediaType.MOVIE, "Пример фильма", russian);
		Media tvShow = createMedia(42L, MediaType.TV, "Example series", english);
		mediaRepository.save(movie);
		mediaRepository.save(translatedMovie);
		mediaRepository.save(tvShow);
		entityManager.flush();
		entityManager.clear();

		Media foundMovie = mediaRepository
			.findByTmdbIdAndMediaTypeAndLanguageId(42L, MediaType.MOVIE, english.getId())
			.orElseThrow();
		Media foundTranslatedMovie = mediaRepository
			.findByTmdbIdAndMediaTypeAndLanguageId(42L, MediaType.MOVIE, russian.getId())
			.orElseThrow();
		Media foundTvShow = mediaRepository
			.findByTmdbIdAndMediaTypeAndLanguageId(42L, MediaType.TV, english.getId())
			.orElseThrow();

		assertEquals(movie.getId(), foundMovie.getId());
		assertEquals(translatedMovie.getId(), foundTranslatedMovie.getId());
		assertEquals(tvShow.getId(), foundTvShow.getId());
	}

	@Test
	void returnsEmptyWhenTmdbIdAndMediaTypeDoNotMatch() {
		Language english = saveLanguage("en-US");
		Language russian = saveLanguage("ru-RU");
		mediaRepository.saveAndFlush(createMedia(42L, MediaType.MOVIE, "Example movie", english));
		entityManager.clear();

		assertTrue(mediaRepository
			.findByTmdbIdAndMediaTypeAndLanguageId(99L, MediaType.MOVIE, english.getId())
			.isEmpty());
		assertTrue(mediaRepository
			.findByTmdbIdAndMediaTypeAndLanguageId(42L, MediaType.TV, english.getId())
			.isEmpty());
		assertTrue(mediaRepository
			.findByTmdbIdAndMediaTypeAndLanguageId(42L, MediaType.MOVIE, russian.getId())
			.isEmpty());
	}

	@Test
	void findsTitlesByCaseInsensitiveSubstringAndExcludesNonMatches() {
		Language english = saveLanguage("en-US");
		Language russian = saveLanguage("ru-RU");
		Media firstMatch = createMedia(1L, MediaType.MOVIE, "A Quiet Place", english);
		Media secondMatch = createMedia(2L, MediaType.TV, "quiet moments", russian);
		mediaRepository.save(firstMatch);
		mediaRepository.save(secondMatch);
		mediaRepository.save(createMedia(3L, MediaType.MOVIE, "Unrelated title", english));
		entityManager.flush();
		entityManager.clear();

		Set<Long> foundIds = mediaRepository.findByTitleContainingIgnoreCaseAndLanguageId("QUIET", english.getId())
			                     .stream()
			                     .map(Media::getId)
			                     .collect(Collectors.toSet());

		assertEquals(Set.of(firstMatch.getId()), foundIds);
	}

	@Test
	void returnsEmptyWhenNoTitleContainsSearchTerm() {
		Language english = saveLanguage("en-US");
		mediaRepository.saveAndFlush(createMedia(1L, MediaType.MOVIE, "Existing title", english));
		entityManager.clear();

		assertTrue(mediaRepository.findByTitleContainingIgnoreCaseAndLanguageId("missing", english.getId()).isEmpty());
	}

	private Language saveLanguage(String code) {
		return entityManager.persistAndFlush(new Language(null, code));
	}

	private static Media createMedia(Long tmdbId, MediaType mediaType, String title, Language language) {
		return Media.builder()
			       .tmdbId(tmdbId)
			       .mediaType(mediaType)
			       .language(language)
			       .title(title)
			       .build();
	}
}