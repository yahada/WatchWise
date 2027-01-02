package com.yahada.repository.user;

import com.yahada.entity.enums.MediaType;
import com.yahada.entity.enums.Preference;
import com.yahada.entity.user.UserMediaPreference;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
	"spring.flyway.enabled=false",
	"spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
class UserMediaPreferencesRepositoryTest {
	@Autowired private UserMediaPreferencesRepository repository;

	@Test
	void findsPreferenceByUserMediaTypeAndTmdbId() {
		UserMediaPreference entry = new UserMediaPreference();
		entry.setUserId(7L);
		entry.setTmdbId(42L);
		entry.setMediaType(MediaType.MOVIE);
		entry.setPreference(Preference.LIKED);
		repository.saveAndFlush(entry);

		assertThat(repository.findByUserIdAndMediaTypeAndTmdbId(7L, MediaType.MOVIE, 42L)).contains(entry);
		assertThat(repository.findByUserIdAndMediaTypeAndTmdbId(7L, MediaType.TV, 42L)).isEmpty();
		assertThat(repository.findByUserIdAndMediaTypeAndTmdbId(8L, MediaType.MOVIE, 42L)).isEmpty();
		assertThat(repository.findByUserIdAndMediaTypeAndTmdbIdAndPreference(7L, MediaType.MOVIE, 42L, Preference.LIKED))
			.contains(entry);
		assertThat(repository.findByUserIdAndMediaTypeAndTmdbIdAndPreference(7L, MediaType.MOVIE, 42L, Preference.DISLIKED))
			.isEmpty();
	}
}
