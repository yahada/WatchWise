package com.yahada.repository.media;

import com.yahada.entity.enums.CreditType;
import com.yahada.entity.enums.MediaType;
import com.yahada.entity.media.Media;
import com.yahada.entity.media.MediaCredit;
import com.yahada.entity.person.Person;
import com.yahada.entity.user.Language;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest(properties = {
	"spring.flyway.enabled=false",
	"spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
class MediaCreditRepositoryTest {
	@Autowired
	private TestEntityManager entityManager;

	@Test
	void persistsCreditReferenceToLocalizedPersonByPersonId() {
		Language language = entityManager.persistAndFlush(new Language(null, "ru-RU"));
		Person person = Person.builder()
			.tmdbId(42L)
			.language(language)
			.name("Джейн Доу")
			.build();
		entityManager.persistAndFlush(person);
		Media media = Media.builder()
			.tmdbId(7L)
			.mediaType(MediaType.MOVIE)
			.language(language)
			.title("Фильм")
			.build();
		MediaCredit credit = new MediaCredit();
		credit.setPerson(person);
		credit.setCreditType(CreditType.CAST);
		media.addCredit(credit);
		entityManager.persistAndFlush(media);
		Long personId = person.getId();
		Long creditId = credit.getId();
		entityManager.clear();

		MediaCredit persistedCredit = entityManager.find(MediaCredit.class, creditId);

		assertEquals(personId, persistedCredit.getPerson().getId());
		assertEquals("Джейн Доу", persistedCredit.getPerson().getName());
	}
}