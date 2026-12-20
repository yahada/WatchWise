package com.yahada.repository.person;

import com.yahada.entity.enums.CreditType;
import com.yahada.entity.enums.MediaType;
import com.yahada.entity.media.Media;
import com.yahada.entity.person.Person;
import com.yahada.entity.person.PersonCredit;
import com.yahada.entity.user.Language;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest(properties = {
	"spring.flyway.enabled=false",
	"spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
class PersonRepositoryTest {
	@Autowired
	private PersonRepository personRepository;

	@Autowired
	private TestEntityManager entityManager;

	@Test
	void findsPersonByTmdbIdAndLanguage() {
		Language english = saveLanguage("en-US");
		Language russian = saveLanguage("ru-RU");
		Person person = createPerson(42L, "Jane Doe", english);
		Person translatedPerson = createPerson(42L, "Джейн Доу", russian);
		personRepository.saveAndFlush(person);
		personRepository.saveAndFlush(translatedPerson);
		entityManager.clear();

		Person foundPerson = personRepository.findByTmdbIdAndLanguageId(42L, english.getId()).orElseThrow();
		Person foundTranslatedPerson = personRepository
			.findByTmdbIdAndLanguageId(42L, russian.getId())
			.orElseThrow();

		assertEquals(person.getId(), foundPerson.getId());
		assertEquals("Jane Doe", foundPerson.getName());
		assertEquals(translatedPerson.getId(), foundTranslatedPerson.getId());
		assertEquals("Джейн Доу", foundTranslatedPerson.getName());
	}

	@Test
	void returnsEmptyWhenPersonTmdbIdDoesNotExist() {
		Language english = saveLanguage("en-US");
		personRepository.saveAndFlush(createPerson(42L, "Jane Doe", english));
		entityManager.clear();

		assertTrue(personRepository.findByTmdbIdAndLanguageId(99L, english.getId()).isEmpty());
	}

	@Test
	void findsAllPeopleWhoseTmdbIdsAreInTheProvidedCollection() {
		Language english = saveLanguage("en-US");
		Language russian = saveLanguage("ru-RU");
		Person firstPerson = createPerson(10L, "Jane Doe", english);
		Person secondPerson = createPerson(20L, "John Doe", english);
		personRepository.save(firstPerson);
		personRepository.save(secondPerson);
		personRepository.save(createPerson(30L, "Other Person", russian));
		entityManager.flush();
		entityManager.clear();

		Set<Long> foundTmdbIds = personRepository.findAllByTmdbIdInAndLanguageId(Set.of(10L, 30L, 99L), english.getId())
			                         .stream()
			                         .map(Person::getTmdbId)
			                         .collect(Collectors.toSet());

		assertEquals(Set.of(10L), foundTmdbIds);
		assertEquals(
			Set.of(30L),
			personRepository.findAllByTmdbIdInAndLanguageId(Set.of(10L, 30L, 99L), russian.getId())
				.stream()
				.map(Person::getTmdbId)
				.collect(Collectors.toSet())
		);
	}

	@Test
	void returnsEmptyWhenTmdbIdCollectionIsEmptyOrHasNoMatches() {
		Language english = saveLanguage("en-US");
		personRepository.saveAndFlush(createPerson(42L, "Jane Doe", english));
		entityManager.clear();

		assertTrue(personRepository.findAllByTmdbIdInAndLanguageId(Set.of(), english.getId()).isEmpty());
		assertTrue(personRepository.findAllByTmdbIdInAndLanguageId(Set.of(99L), english.getId()).isEmpty());
	}

	@Test
	void findsPeopleByCaseInsensitiveNameSubstring() {
		Language english = saveLanguage("en-US");
		Language russian = saveLanguage("ru-RU");
		Person firstMatch = createPerson(1L, "Jane Doe", english);
		Person secondMatch = createPerson(2L, "Janet Smith", english);
		personRepository.save(firstMatch);
		personRepository.save(secondMatch);
		personRepository.save(createPerson(3L, "John Smith", russian));
		entityManager.flush();
		entityManager.clear();

		Set<Long> foundTmdbIds = personRepository
			                         .getPersonByNameContainingIgnoreCaseAndLanguageId("jAn", english.getId())
			                         .stream()
			                         .map(Person::getTmdbId)
			                         .collect(Collectors.toSet());

		assertEquals(Set.of(1L, 2L), foundTmdbIds);
	}

	@Test
	void returnsEmptyWhenNoPersonNameContainsSearchTerm() {
		Language english = saveLanguage("en-US");
		personRepository.saveAndFlush(createPerson(1L, "Jane Doe", english));
		entityManager.clear();

		assertTrue(personRepository
			.getPersonByNameContainingIgnoreCaseAndLanguageId("missing", english.getId())
			.isEmpty());
	}

	@Test
	void addsFilmographyCreditsWithoutRemovingExistingOnes() {
		Language language = saveLanguage("en-US");
		Long personId = personRepository.saveAndFlush(createPerson(42L, "Jane Doe", language)).getId();
		entityManager.clear();

		Person person = personRepository.findById(personId).orElseThrow();
		PersonCredit firstCredit = createCredit(100L, language.getId());
		person.addCredits(List.of(firstCredit));
		entityManager.flush();
		entityManager.clear();

		person = personRepository.findById(personId).orElseThrow();
		assertEquals(100L, person.getCredits().getFirst().getMedia().getTmdbId());
		person.addCredits(List.of(createCredit(200L, language.getId())));
		entityManager.flush();
		entityManager.clear();

		person = personRepository.findById(personId).orElseThrow();
		assertEquals(2, person.getCredits().size());
		assertEquals(Set.of(100L, 200L), person.getCredits().stream()
			.map(credit -> credit.getMedia().getTmdbId())
			.collect(Collectors.toSet()));
	}

	private PersonCredit createCredit(Long mediaTmdbId, Long languageId) {
		Media media = entityManager.persist(Media.builder()
			.tmdbId(mediaTmdbId)
			.mediaType(MediaType.MOVIE)
			.title("Example Movie")
			.language(entityManager.find(Language.class, languageId))
			.build());
		PersonCredit credit = new PersonCredit();
		credit.setMedia(media);
		credit.setCreditType(CreditType.CAST);
		return credit;
	}

	private Language saveLanguage(String code) {
		return entityManager.persistAndFlush(new Language(null, code));
	}

	private static Person createPerson(Long tmdbId, String name, Language language) {
		return Person.builder()
			       .tmdbId(tmdbId)
			       .language(language)
			       .name(name)
			       .build();
	}
}
