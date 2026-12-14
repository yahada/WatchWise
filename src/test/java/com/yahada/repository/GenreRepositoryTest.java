package com.yahada.repository;

import com.yahada.entity.media.Genre;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
class GenreRepositoryTest {
	@Autowired
	private GenreRepository genreRepository;

	@Autowired
	private TestEntityManager entityManager;

	@Test
	void findsGenreByTmdbId() {
		Genre genre = new Genre(28L, "Action");
		genreRepository.saveAndFlush(genre);
		entityManager.clear();

		Genre foundGenre = genreRepository.findByTmdbId(28L).orElseThrow();

		assertEquals(genre.getId(), foundGenre.getId());
		assertEquals("Action", foundGenre.getName());
	}

	@Test
	void returnsEmptyWhenGenreTmdbIdDoesNotExist() {
		genreRepository.saveAndFlush(new Genre(28L, "Action"));
		entityManager.clear();

		assertTrue(genreRepository.findByTmdbId(99L).isEmpty());
	}
}