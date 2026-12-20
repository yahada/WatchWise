package com.yahada.mapper.person;

import com.yahada.dto.person.PersonCreditDto;
import com.yahada.dto.person.PersonDto;
import com.yahada.dto.person.PersonShortInfoDto;
import com.yahada.entity.enums.MediaType;
import com.yahada.entity.person.Person;
import com.yahada.integration.tmdb.dto.person.TmdbPersonCreditDto;
import com.yahada.integration.tmdb.dto.person.TmdbPersonCredits;
import com.yahada.integration.tmdb.dto.person.TmdbPersonResponse;
import com.yahada.integration.tmdb.dto.search.TmdbPersonSearchResult;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PersonMapperTest {
	private static final String IMAGE_BASE_URL = "https://images.example.test";
	private final PersonMapper mapper = new PersonMapper(IMAGE_BASE_URL);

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
			null,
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
		assertTrue(person.getCredits().isEmpty());
	}

	@Test
	void mapsMissingOrBlankProfileDatesToNull() {
		Person person = mapper.mapToPerson(new TmdbPersonResponse(
			43L, "No Dates", null, "", null, null, null, null, null
		));

		assertNull(person.getBirthday());
		assertNull(person.getDeathday());
	}

	@Test
	void rejectsInvalidProfileDate() {
		TmdbPersonResponse response = new TmdbPersonResponse(
			44L, "Invalid Date", "12-05-1980", null, null, null, null, null, null
		);

		assertThrows(DateTimeParseException.class, () -> mapper.mapToPerson(response));
	}

	@Test
	void mapsPersonAndBothFilmographyListsToDto() {
		Person person = createPerson();
		TmdbPersonResponse response = new TmdbPersonResponse(
			42L, "Jane Doe", "1980-05-12", "2020-06-13", "London, England",
			"A detailed biography", "/jane.jpg",
			new TmdbPersonCredits(List.of(
				new TmdbPersonCreditDto(100L, "Example Movie", null, "/movie.jpg", "Lead", null)
			), List.of()),
			new TmdbPersonCredits(
				List.of(new TmdbPersonCreditDto(200L, null, "Example Show", null, "Guest", null)),
				List.of(new TmdbPersonCreditDto(200L, null, "Example Show", null, null, "Director"))
			)
		);

		mapper.updatePerson(person, response);
		person.addCredits(mapper.mapToCredits(response));
		assertEquals(3, person.getCredits().size());
		person.getCredits().forEach(credit -> assertSame(person, credit.getPerson()));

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
}
