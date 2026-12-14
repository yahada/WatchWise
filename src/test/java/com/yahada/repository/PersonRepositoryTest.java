package com.yahada.repository;

import com.yahada.entity.person.Person;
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
class PersonRepositoryTest {
	@Autowired
	private PersonRepository personRepository;

	@Autowired
	private TestEntityManager entityManager;

	@Test
	void findsPersonByTmdbId() {
		Person person = createPerson(42L, "Jane Doe");
		personRepository.saveAndFlush(person);
		entityManager.clear();

		Person foundPerson = personRepository.findByTmdbId(42L).orElseThrow();

		assertEquals(person.getId(), foundPerson.getId());
		assertEquals("Jane Doe", foundPerson.getName());
	}

	@Test
	void returnsEmptyWhenPersonTmdbIdDoesNotExist() {
		personRepository.saveAndFlush(createPerson(42L, "Jane Doe"));
		entityManager.clear();

		assertTrue(personRepository.findByTmdbId(99L).isEmpty());
	}

	@Test
	void findsAllPeopleWhoseTmdbIdsAreInTheProvidedCollection() {
		Person firstPerson = createPerson(10L, "Jane Doe");
		Person secondPerson = createPerson(20L, "John Doe");
		personRepository.save(firstPerson);
		personRepository.save(secondPerson);
		personRepository.save(createPerson(30L, "Other Person"));
		entityManager.flush();
		entityManager.clear();

		Set<Long> foundTmdbIds = personRepository.findAllByTmdbIdIn(Set.of(10L, 30L, 99L))
			                         .stream()
			                         .map(Person::getTmdbId)
			                         .collect(Collectors.toSet());

		assertEquals(Set.of(10L, 30L), foundTmdbIds);
	}

	@Test
	void returnsEmptyWhenTmdbIdCollectionIsEmptyOrHasNoMatches() {
		personRepository.saveAndFlush(createPerson(42L, "Jane Doe"));
		entityManager.clear();

		assertTrue(personRepository.findAllByTmdbIdIn(Set.of()).isEmpty());
		assertTrue(personRepository.findAllByTmdbIdIn(Set.of(99L)).isEmpty());
	}

	@Test
	void findsPeopleByCaseInsensitiveNameSubstring() {
		Person firstMatch = createPerson(1L, "Jane Doe");
		Person secondMatch = createPerson(2L, "Janet Smith");
		personRepository.save(firstMatch);
		personRepository.save(secondMatch);
		personRepository.save(createPerson(3L, "John Smith"));
		entityManager.flush();
		entityManager.clear();

		Set<Long> foundTmdbIds = personRepository.getPersonByNameContainingIgnoreCase("jAn")
			                         .stream()
			                         .map(Person::getTmdbId)
			                         .collect(Collectors.toSet());

		assertEquals(Set.of(1L, 2L), foundTmdbIds);
	}

	@Test
	void returnsEmptyWhenNoPersonNameContainsSearchTerm() {
		personRepository.saveAndFlush(createPerson(1L, "Jane Doe"));
		entityManager.clear();

		assertTrue(personRepository.getPersonByNameContainingIgnoreCase("missing").isEmpty());
	}

	private static Person createPerson(Long tmdbId, String name) {
		return Person.builder()
			       .tmdbId(tmdbId)
			       .name(name)
			       .build();
	}
}