package com.yahada.mapper;

import com.yahada.dto.person.PersonCreditDto;
import com.yahada.dto.person.PersonDto;
import com.yahada.dto.person.PersonShortInfoDto;
import com.yahada.entity.enums.CreditType;
import com.yahada.entity.enums.MediaType;
import com.yahada.entity.media.Media;
import com.yahada.entity.media.MediaCredit;
import com.yahada.entity.person.Person;
import com.yahada.integration.tmdb.dto.responses.TmdbPersonResponse;
import com.yahada.integration.tmdb.dto.search.TmdbPersonSearchResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class PersonMapperTest {
	private final String IMAGE_BASE_URL;
	private final PersonMapper mapper;

	PersonMapperTest(@Value("${tmdb.api.image-base-url}") String imageBaseUrl) {
		IMAGE_BASE_URL = imageBaseUrl;
		mapper = new PersonMapper(IMAGE_BASE_URL);
	}

	@Test
	void mapsCompleteTmdbProfileToPersonEntity() {
		TmdbPersonResponse response = new TmdbPersonResponse(
			42L,
			"Jane Doe",
			"1980-05-12",
			"2020-06-13",
			"London, England",
			"A detailed biography",
			"/jane.jpg",
			null
		);

		Person person = mapper.mapToPerson(response);

		assertEquals(42L, person.getTmdbId());
		assertEquals("Jane Doe", person.getName());
		assertEquals(LocalDate.of(1980, 5, 12), person.getBirthday());
		assertEquals(LocalDate.of(2020, 6, 13), person.getDeathday());
		assertEquals("London, England", person.getPlaceOfBirth());
		assertEquals("A detailed biography", person.getBiography());
		assertEquals("/jane.jpg", person.getProfilePath());
		assertTrue(person.getPersonAsCast().isEmpty());
		assertTrue(person.getPersonAsCrew().isEmpty());
	}

	@Test
	void mapsMissingOrBlankProfileDatesToNull() {
		Person person = mapper.mapToPerson(new TmdbPersonResponse(
			43L, "No Dates", null, "", null, null, null, null
		));

		assertNull(person.getBirthday());
		assertNull(person.getDeathday());
	}

	@Test
	void rejectsInvalidProfileDate() {
		TmdbPersonResponse response = new TmdbPersonResponse(
			44L, "Invalid Date", "12-05-1980", null, null, null, null, null
		);

		assertThrows(DateTimeParseException.class, () -> mapper.mapToPerson(response));
	}

	@Test
	void createsMinimalPersonFromMediaCredit() {
		MediaCredit credit = new MediaCredit();
		credit.setPersonTmdbId(45L);
		credit.setName("Credit Name");
		credit.setPosterPath("/credit-profile.jpg");
		credit.setCharacter("Role");
		credit.setJob("Job");

		Person person = mapper.mapToPerson(credit);

		assertEquals(45L, person.getTmdbId());
		assertEquals("Credit Name", person.getName());
		assertEquals("/credit-profile.jpg", person.getProfilePath());
		assertNull(person.getBirthday());
		assertNull(person.getDeathday());
		assertNull(person.getPlaceOfBirth());
		assertNull(person.getBiography());
	}

	@Test
	void mapsPersonAndBothFilmographyListsToDto() {
		Media movie = createMedia(100L, MediaType.MOVIE, "Example Movie", "/movie.jpg");
		Media tvShow = createMedia(200L, MediaType.TV, "Example Show", null);
		Person person = createPerson();
		MediaCredit castCredit = createCredit(person, movie, CreditType.CAST, "Lead", null);
		MediaCredit anotherCastCredit = createCredit(person, tvShow, CreditType.CAST, "Guest", null);
		MediaCredit crewCredit = createCredit(person, tvShow, CreditType.CREW, null, "Director");
		person.setPersonAsCast(List.of(castCredit, anotherCastCredit));
		person.setPersonAsCrew(List.of(crewCredit));

		assertSame(person, castCredit.getPerson());
		assertSame(person, anotherCastCredit.getPerson());
		assertSame(person, crewCredit.getPerson());
		assertSame(tvShow, anotherCastCredit.getMedia());
		assertSame(tvShow, crewCredit.getMedia());

		PersonDto dto = mapper.mapToPersonDto(person);

		assertEquals(new PersonDto(
			42L,
			"Jane Doe",
			LocalDate.of(1980, 5, 12),
			LocalDate.of(2020, 6, 13),
			"London, England",
			"A detailed biography",
			IMAGE_BASE_URL + "/jane.jpg",
			List.of(
				new PersonCreditDto(100L, MediaType.MOVIE, "Example Movie",
					IMAGE_BASE_URL + "/movie.jpg", "Lead", null),
				new PersonCreditDto(200L, MediaType.TV, "Example Show", null, "Guest", null)
			),
			List.of(new PersonCreditDto(200L, MediaType.TV, "Example Show", null, null, "Director"))
		), dto);
	}

	@Test
	void mapsPersonWithoutImageOrCreditsToDto() {
		Person person = createPerson(46L, "Minimal Person", null);

		assertEquals(new PersonDto(
			46L, "Minimal Person", null, null, null, null, null, List.of(), List.of()
		), mapper.mapToPersonDto(person));
	}

	@Test
	void mapsPersonEntityToShortInfoAndOmitsMissingImageUrl() {
		Person personWithImage = createPerson(47L, "Jane Doe", "/jane.jpg");
		Person personWithoutImage = createPerson(48L, "No Image", null);

		assertEquals(new PersonShortInfoDto(47L, "Jane Doe", IMAGE_BASE_URL + "/jane.jpg"),
			mapper.mapToShortInfo(personWithImage));
		assertEquals(new PersonShortInfoDto(48L, "No Image", null), mapper.mapToShortInfo(personWithoutImage));
	}

	@Test
	void mapsTmdbPersonSearchResultToShortInfoAndOmitsMissingImageUrl() {
		assertEquals(new PersonShortInfoDto(49L, "Search Match", IMAGE_BASE_URL + "/match.jpg"),
			mapper.mapToShortInfo(new TmdbPersonSearchResult(49L, "Search Match", "/match.jpg", "Acting")));
		assertEquals(new PersonShortInfoDto(50L, "No Image", null),
			mapper.mapToShortInfo(new TmdbPersonSearchResult(50L, "No Image", null, null)));
	}

	private static Media createMedia(Long tmdbId, MediaType mediaType, String title, String posterPath) {
		return Media.builder()
			       .tmdbId(tmdbId)
			       .mediaType(mediaType)
			       .title(title)
			       .posterPath(posterPath)
			       .build();
	}

	private static Person createPerson() {
		return Person.builder()
			       .tmdbId(42L)
			       .name("Jane Doe")
			       .birthday(LocalDate.of(1980, 5, 12))
			       .deathday(LocalDate.of(2020, 6, 13))
			       .placeOfBirth("London, England")
			       .biography("A detailed biography")
			       .profilePath("/jane.jpg")
			       .build();
	}

	private static Person createPerson(Long tmdbId, String name, String profilePath) {
		return Person.builder()
			       .tmdbId(tmdbId)
			       .name(name)
			       .profilePath(profilePath)
			       .build();
	}

	private static MediaCredit createCredit(Person person, Media media, CreditType type, String character, String job) {
		MediaCredit credit = new MediaCredit();
		credit.setMedia(media);
		credit.setPerson(person);
		credit.setPersonTmdbId(person.getTmdbId());
		credit.setCreditType(type);
		credit.setCharacter(character);
		credit.setJob(job);
		return credit;
	}
}