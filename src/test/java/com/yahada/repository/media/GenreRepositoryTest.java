package com.yahada.repository.media;

import com.yahada.entity.media.Genre;
import com.yahada.entity.user.Language;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest(properties = {
	"spring.flyway.enabled=false",
	"spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
class GenreRepositoryTest {
	@Autowired
	private GenreRepository genreRepository;

	@Autowired
	private TestEntityManager entityManager;

	@Test
	void findsGenreByTmdbIdAndLanguage() {
		Language english = saveLanguage("en-US");
		Language russian = saveLanguage("ru-RU");
		Genre genre = new Genre(28L, "Action");
		genre.setLanguage(english);
		Genre translatedGenre = new Genre(28L, "Экшен");
		translatedGenre.setLanguage(russian);
		genreRepository.saveAndFlush(genre);
		genreRepository.saveAndFlush(translatedGenre);
		entityManager.clear();

		Genre foundGenre = genreRepository.findByTmdbIdAndLanguageId(28L, english.getId()).orElseThrow();
		Genre foundTranslatedGenre = genreRepository.findByTmdbIdAndLanguageId(28L, russian.getId()).orElseThrow();

		assertEquals(genre.getId(), foundGenre.getId());
		assertEquals("Action", foundGenre.getName());
		assertEquals(translatedGenre.getId(), foundTranslatedGenre.getId());
		assertEquals("Экшен", foundTranslatedGenre.getName());
	}

	@Test
	void returnsEmptyWhenGenreTmdbIdDoesNotExist() {
		Language english = saveLanguage("en-US");
		Language russian = saveLanguage("ru-RU");
		Genre genre = new Genre(28L, "Action");
		genre.setLanguage(english);
		genreRepository.saveAndFlush(genre);
		entityManager.clear();

		assertTrue(genreRepository.findByTmdbIdAndLanguageId(99L, english.getId()).isEmpty());
		assertTrue(genreRepository.findByTmdbIdAndLanguageId(28L, russian.getId()).isEmpty());
	}

	private Language saveLanguage(String code) {
		return entityManager.persistAndFlush(new Language(null, code));
	}
}