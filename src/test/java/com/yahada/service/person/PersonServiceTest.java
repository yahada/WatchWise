package com.yahada.service.person;

import com.yahada.dto.person.PersonDto;
import com.yahada.dto.person.PersonShortInfoDto;
import com.yahada.entity.enums.MediaType;
import com.yahada.entity.media.Media;
import com.yahada.entity.media.MediaCredit;
import com.yahada.entity.person.Person;
import com.yahada.entity.person.PersonCredit;
import com.yahada.entity.user.Language;
import com.yahada.integration.tmdb.TmdbClient;
import com.yahada.integration.tmdb.dto.person.TmdbPersonResponse;
import com.yahada.integration.tmdb.dto.search.TmdbMovieSearchResult;
import com.yahada.integration.tmdb.dto.search.TmdbMultiSearchResponse;
import com.yahada.integration.tmdb.dto.search.TmdbPersonSearchResult;
import com.yahada.integration.tmdb.dto.search.TmdbTvSearchResult;
import com.yahada.mapper.person.PersonMapper;
import com.yahada.repository.media.MediaRepository;
import com.yahada.repository.person.PersonRepository;
import com.yahada.service.user.UserSettingsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PersonServiceTest {
	private static final Long USER_ID = 101L;
	private static final Long LANGUAGE_ID = 1L;
	private static final String LANGUAGE_CODE = "en-US";
	private static final Language LANGUAGE = new Language(LANGUAGE_ID, LANGUAGE_CODE);

	private PersonRepository personRepository;
	private MediaRepository mediaRepository;
	private TmdbClient tmdbClient;
	private PersonMapper personMapper;
	private PersonService personService;

	@BeforeEach
	void setUp() {
		personRepository = mock(PersonRepository.class);
		mediaRepository = mock(MediaRepository.class);
		UserSettingsService userSettingsService = mock(UserSettingsService.class);
		tmdbClient = mock(TmdbClient.class);
		personMapper = mock(PersonMapper.class);

		personService = new PersonService(personRepository, userSettingsService, tmdbClient, personMapper, mediaRepository);
		when(userSettingsService.getUserLanguage(USER_ID)).thenReturn(LANGUAGE);
	}

	@Test
	void returnsCachedPersonWithoutCallingTmdbOrSaving() {
		Long tmdbId = 42L;
		Person person = createPerson(tmdbId, "Jane Doe", "/jane.jpg");
		person.setDetailsFetchedAt(LocalDateTime.now());
		PersonDto expectedDto = createPersonDto(tmdbId);

		when(personRepository.findByTmdbIdAndLanguageId(tmdbId, LANGUAGE_ID)).thenReturn(Optional.of(person));
		when(personMapper.mapToPersonDto(person)).thenReturn(expectedDto);

		PersonDto result = personService.getOrFetchPersonById(tmdbId, USER_ID);

		assertSame(expectedDto, result);
		verify(personRepository).findByTmdbIdAndLanguageId(tmdbId, LANGUAGE_ID);
		verify(personMapper).mapToPersonDto(person);
		verify(tmdbClient, never()).getPersonResponse(tmdbId, LANGUAGE_CODE);
		verify(personRepository, never()).save(any(Person.class));
	}

	@Test
	void fetchesMapsAndSavesPersonWhenCacheMisses() {
		Long tmdbId = 42L;
		TmdbPersonResponse response = createPersonResponse(tmdbId);
		Person mappedPerson = createPerson(tmdbId, "Jane Doe", "/jane.jpg");
		Person savedPerson = createPerson(tmdbId, "Jane Doe", "/jane.jpg");
		PersonDto expectedDto = createPersonDto(tmdbId);

		when(personRepository.findByTmdbIdAndLanguageId(tmdbId, LANGUAGE_ID)).thenReturn(Optional.empty());
		when(tmdbClient.getPersonResponse(tmdbId, LANGUAGE_CODE)).thenReturn(response);
		when(personMapper.mapToPerson(response)).thenReturn(mappedPerson);
		when(personRepository.save(mappedPerson)).thenReturn(savedPerson);
		when(personMapper.mapToPersonDto(savedPerson)).thenReturn(expectedDto);

		PersonDto result = personService.getOrFetchPersonById(tmdbId, USER_ID);

		assertSame(expectedDto, result);
		verify(tmdbClient).getPersonResponse(tmdbId, LANGUAGE_CODE);
		verify(personMapper).mapToPerson(response);
		verify(personRepository).save(mappedPerson);
		verify(personMapper).mapToPersonDto(savedPerson);
	}

	@Test
	void reusesCachedMovieAndSavesMissingShowOnceWhenLoadingFilmography() {
		Person person = createPerson(42L, "Jane Doe", "/jane.jpg");
		TmdbPersonResponse response = createPersonResponse(42L);
		Media storedMovie = Media.builder().tmdbId(10L).mediaType(MediaType.MOVIE).title("Existing title").build();
		PersonCredit movieCredit = createFilmographyCredit(10L, MediaType.MOVIE);
		PersonCredit showCredit = createFilmographyCredit(10L, MediaType.TV);
		PersonCredit secondShowCredit = createFilmographyCredit(10L, MediaType.TV);
		Media show = showCredit.getMedia();

		when(personRepository.findByTmdbIdAndLanguageId(42L, LANGUAGE_ID)).thenReturn(Optional.of(person));
		when(tmdbClient.getPersonResponse(42L, LANGUAGE_CODE)).thenReturn(response);
		when(personMapper.mapToCredits(response)).thenReturn(List.of(movieCredit, showCredit, secondShowCredit));
		when(mediaRepository.findAllByTmdbIdInAndLanguageId(Set.of(10L), LANGUAGE_ID))
			.thenReturn(List.of(storedMovie));
		when(mediaRepository.save(show)).thenReturn(show);

		personService.getOrFetchPersonById(42L, USER_ID);

		assertEquals(List.of(movieCredit, showCredit, secondShowCredit), person.getCredits());
		assertSame(storedMovie, movieCredit.getMedia());
		assertEquals("Existing title", storedMovie.getTitle());
		assertSame(show, secondShowCredit.getMedia());
		assertSame(LANGUAGE, show.getLanguage());
		assertNull(show.getDetailsFetchedAt());
		verify(mediaRepository).save(any(Media.class));
		verify(mediaRepository).save(show);
	}

	private static PersonCredit createFilmographyCredit(Long tmdbId, MediaType type) {
		PersonCredit credit = new PersonCredit();
		credit.setMedia(Media.builder().tmdbId(tmdbId).mediaType(type).title("Title from credits").build());
		return credit;
	}

	@Test
	void propagatesTmdbFailureWithoutMappingOrSavingPerson() {
		Long tmdbId = 42L;
		RuntimeException tmdbFailure = new IllegalStateException("TMDB unavailable");

		when(personRepository.findByTmdbIdAndLanguageId(tmdbId, LANGUAGE_ID)).thenReturn(Optional.empty());
		when(tmdbClient.getPersonResponse(tmdbId, LANGUAGE_CODE)).thenThrow(tmdbFailure);

		RuntimeException result = assertThrows(
			RuntimeException.class,
			() -> personService.getOrFetchPersonById(tmdbId, USER_ID)
		);

		assertSame(tmdbFailure, result);
		verify(tmdbClient).getPersonResponse(tmdbId, LANGUAGE_CODE);
		verify(personMapper, never()).mapToPerson(any(TmdbPersonResponse.class));
		verify(personRepository, never()).save(any(Person.class));
		verify(personMapper, never()).mapToPersonDto(any(Person.class));
	}

	@Test
	void propagatesPersonSaveFailureWithoutMappingDto() {
		Long tmdbId = 42L;
		TmdbPersonResponse response = createPersonResponse(tmdbId);
		Person person = createPerson(tmdbId, "Jane Doe", "/jane.jpg");
		RuntimeException saveFailure = new IllegalStateException("Could not save person");

		when(personRepository.findByTmdbIdAndLanguageId(tmdbId, LANGUAGE_ID)).thenReturn(Optional.empty());
		when(tmdbClient.getPersonResponse(tmdbId, LANGUAGE_CODE)).thenReturn(response);
		when(personMapper.mapToPerson(response)).thenReturn(person);
		when(personRepository.save(person)).thenThrow(saveFailure);

		RuntimeException result = assertThrows(
			RuntimeException.class,
			() -> personService.getOrFetchPersonById(tmdbId, USER_ID)
		);

		assertSame(saveFailure, result);
		verify(personMapper, never()).mapToPersonDto(any(Person.class));
	}

	@Test
	void propagatesPersonMappingFailureWithoutSaving() {
		Long tmdbId = 42L;
		TmdbPersonResponse response = createPersonResponse(tmdbId);
		RuntimeException mappingFailure = new IllegalArgumentException("Invalid person profile");

		when(personRepository.findByTmdbIdAndLanguageId(tmdbId, LANGUAGE_ID)).thenReturn(Optional.empty());
		when(tmdbClient.getPersonResponse(tmdbId, LANGUAGE_CODE)).thenReturn(response);
		when(personMapper.mapToPerson(response)).thenThrow(mappingFailure);

		RuntimeException result = assertThrows(
			RuntimeException.class,
			() -> personService.getOrFetchPersonById(tmdbId, USER_ID)
		);

		assertSame(mappingFailure, result);
		verify(personRepository, never()).save(any(Person.class));
		verify(personMapper, never()).mapToPersonDto(any(Person.class));
	}

	@Test
	void skipsCreditLookupWhenCreditsAreEmptyOrHaveNoPersonIds() {
		MediaCredit withoutPersonId = createCredit(null, "Unknown Person", "/unknown.jpg");

		personService.ensurePeopleExistForCredits(List.of(), LANGUAGE);
		personService.ensurePeopleExistForCredits(List.of(withoutPersonId), LANGUAGE);

		verifyNoInteractions(personRepository, personMapper);
	}

	@Test
	void createsEachMissingPersonOnceUsingTheFirstCreditForDuplicateTmdbIds() {
		MediaCredit firstCredit = createCredit(10L, "First Name", "/first.jpg");
		MediaCredit duplicateCredit = createCredit(10L, "Duplicate Name", "/duplicate.jpg");
		MediaCredit anotherCredit = createCredit(20L, "Second Name", "/second.jpg");
		Person firstPerson = firstCredit.getPerson();
		Person secondPerson = anotherCredit.getPerson();

		when(personRepository.findAllByTmdbIdInAndLanguageId(any(), eq(LANGUAGE_ID))).thenReturn(List.of());
		when(personRepository.saveAll(List.of(firstPerson, secondPerson)))
			.thenReturn(List.of(firstPerson, secondPerson));

		personService.ensurePeopleExistForCredits(List.of(
			firstCredit,
			duplicateCredit,
			createCredit(null, "No ID", null),
			anotherCredit
		), LANGUAGE);

		verify(personRepository).findAllByTmdbIdInAndLanguageId(eq(Set.of(10L, 20L)), eq(LANGUAGE_ID));
		verifyNoInteractions(personMapper);
		verify(personRepository).saveAll(List.of(firstPerson, secondPerson));
		assertSame(firstPerson, firstCredit.getPerson());
		assertSame(firstPerson, duplicateCredit.getPerson());
		assertSame(secondPerson, anotherCredit.getPerson());
	}

	@Test
	void reusesExistingPeopleAndPreservesTheirProfilePaths() {
		MediaCredit creditWithProfile = createCredit(10L, "Existing Name", "/new-profile.jpg");
		MediaCredit creditWithoutProfile = createCredit(20L, "No Profile", null);
		MediaCredit creditWithExistingProfile = createCredit(30L, "Has Profile", "/credit.jpg");
		Person personWithMissingProfile = createPerson(10L, "Existing Name", null);
		Person personWithoutProfile = createPerson(20L, "No Profile", null);
		Person personWithProfile = createPerson(30L, "Has Profile", "/stored-profile.jpg");

		when(personRepository.findAllByTmdbIdInAndLanguageId(any(), eq(LANGUAGE_ID)))
			.thenReturn(List.of(personWithMissingProfile, personWithoutProfile, personWithProfile));

		personService.ensurePeopleExistForCredits(List.of(
			creditWithProfile,
			creditWithoutProfile,
			creditWithExistingProfile
		), LANGUAGE);

		assertSame(personWithMissingProfile, creditWithProfile.getPerson());
		assertSame(personWithoutProfile, creditWithoutProfile.getPerson());
		assertSame(personWithProfile, creditWithExistingProfile.getPerson());
		assertNull(personWithMissingProfile.getProfilePath());
		assertEquals("/stored-profile.jpg", personWithProfile.getProfilePath());
		verify(personRepository, never()).saveAll(any());
		verifyNoInteractions(personMapper);
	}

	@Test
	void doesNotSaveOrMapWhenExistingProfilesDoNotNeedUpdating() {
		MediaCredit credit = createCredit(10L, "Stored Person", "/credit.jpg");
		Person person = createPerson(10L, "Stored Person", "/stored.jpg");

		when(personRepository.findAllByTmdbIdInAndLanguageId(any(), eq(LANGUAGE_ID))).thenReturn(List.of(person));

		personService.ensurePeopleExistForCredits(List.of(credit), LANGUAGE);

		verify(personRepository, never()).saveAll(any());
		verifyNoInteractions(personMapper);
	}

	@Test
	void propagatesCreditPersonLookupFailureWithoutMappingOrSaving() {
		MediaCredit credit = createCredit(10L, "Person", "/person.jpg");
		RuntimeException lookupFailure = new IllegalStateException("Could not load people");

		when(personRepository.findAllByTmdbIdInAndLanguageId(any(), eq(LANGUAGE_ID))).thenThrow(lookupFailure);

		RuntimeException result = assertThrows(
			RuntimeException.class,
			() -> personService.ensurePeopleExistForCredits(List.of(credit), LANGUAGE)
		);

		assertSame(lookupFailure, result);
		verify(personRepository, never()).saveAll(any());
		verifyNoInteractions(personMapper);
	}

	@Test
	void propagatesCreditPersonSaveFailure() {
		MediaCredit credit = createCredit(10L, "Person", "/person.jpg");
		Person person = credit.getPerson();
		RuntimeException saveFailure = new IllegalStateException("Could not save people");

		when(personRepository.findAllByTmdbIdInAndLanguageId(any(), eq(LANGUAGE_ID))).thenReturn(List.of());
		when(personRepository.saveAll(List.of(person))).thenThrow(saveFailure);

		RuntimeException result = assertThrows(
			RuntimeException.class,
			() -> personService.ensurePeopleExistForCredits(List.of(credit), LANGUAGE)
		);

		assertSame(saveFailure, result);
		verifyNoInteractions(personMapper);
		verify(personRepository).saveAll(List.of(person));
	}

	@Test
	void findsPeopleLocallyAndDoesNotCallTmdbWhenLocalMatchesExist() {
		String name = "Jane";
		Person firstPerson = createPerson(10L, "Jane Doe", "/jane.jpg");
		Person secondPerson = createPerson(20L, "Jane Smith", null);
		PersonShortInfoDto firstDto = new PersonShortInfoDto(10L, "Jane Doe", "https://images/jane.jpg");
		PersonShortInfoDto secondDto = new PersonShortInfoDto(20L, "Jane Smith", null);

		when(personRepository.getPersonByNameContainingIgnoreCaseAndLanguageId(name, LANGUAGE_ID))
			.thenReturn(List.of(firstPerson, secondPerson));
		when(personMapper.mapToShortInfo(firstPerson)).thenReturn(firstDto);
		when(personMapper.mapToShortInfo(secondPerson)).thenReturn(secondDto);

		List<PersonShortInfoDto> result = personService.findPersonsByName(name, USER_ID);

		assertEquals(List.of(firstDto, secondDto), result);
		verify(personMapper).mapToShortInfo(firstPerson);
		verify(personMapper).mapToShortInfo(secondPerson);
		verifyNoInteractions(tmdbClient);
	}

	@Test
	void searchesTmdbAndReturnsOnlyPersonResultsWhenLocalSearchIsEmpty() {
		String name = "Jane Doe";
		TmdbPersonSearchResult firstResult = new TmdbPersonSearchResult(10L, "Jane Doe", "/jane.jpg", "Acting");
		TmdbMovieSearchResult movieResult = new TmdbMovieSearchResult(100L, "Jane Doe Movie", null, 7.5);
		TmdbTvSearchResult tvResult = new TmdbTvSearchResult(200L, "Jane Doe Show", null, 8.0);
		TmdbPersonSearchResult secondResult = new TmdbPersonSearchResult(20L, "Jane Smith", null, "Acting");
		TmdbMultiSearchResponse searchResponse = new TmdbMultiSearchResponse(
			1,
			List.of(firstResult, movieResult, tvResult, secondResult),
			1,
			4
		);
		PersonShortInfoDto firstDto = new PersonShortInfoDto(10L, "Jane Doe", "https://images/jane.jpg");
		PersonShortInfoDto secondDto = new PersonShortInfoDto(20L, "Jane Smith", null);

		when(personRepository.getPersonByNameContainingIgnoreCaseAndLanguageId(name, LANGUAGE_ID))
			.thenReturn(List.of());
		when(tmdbClient.getSearchResponse(name, 1, LANGUAGE_CODE)).thenReturn(searchResponse);
		when(personMapper.mapToShortInfo(firstResult)).thenReturn(firstDto);
		when(personMapper.mapToShortInfo(secondResult)).thenReturn(secondDto);

		List<PersonShortInfoDto> result = personService.findPersonsByName(name, USER_ID);

		assertEquals(List.of(firstDto, secondDto), result);
		verify(tmdbClient).getSearchResponse(name, 1, LANGUAGE_CODE);
		verify(personMapper).mapToShortInfo(firstResult);
		verify(personMapper).mapToShortInfo(secondResult);
		verify(personRepository, never()).save(any(Person.class));
	}

	@Test
	void returnsEmptyListWhenLocalAndTmdbSearchHaveNoResults() {
		String name = "Unknown";
		when(personRepository.getPersonByNameContainingIgnoreCaseAndLanguageId(name, LANGUAGE_ID))
			.thenReturn(List.of());
		when(tmdbClient.getSearchResponse(name, 1, LANGUAGE_CODE))
			.thenReturn(new TmdbMultiSearchResponse(1, List.of(), 0, 0));

		List<PersonShortInfoDto> result = personService.findPersonsByName(name, USER_ID);

		assertEquals(List.of(), result);
		verify(tmdbClient).getSearchResponse(name, 1, LANGUAGE_CODE);
		verifyNoInteractions(personMapper);
	}

	@Test
	void propagatesTmdbSearchFailureWhenLocalSearchHasNoResults() {
		String name = "Jane Doe";
		RuntimeException searchFailure = new IllegalStateException("TMDB search unavailable");
		when(personRepository.getPersonByNameContainingIgnoreCaseAndLanguageId(name, LANGUAGE_ID))
			.thenReturn(List.of());
		when(tmdbClient.getSearchResponse(name, 1, LANGUAGE_CODE)).thenThrow(searchFailure);

		RuntimeException result = assertThrows(
			RuntimeException.class,
			() -> personService.findPersonsByName(name, USER_ID)
		);

		assertSame(searchFailure, result);
		verifyNoInteractions(personMapper);
	}

	@Test
	void propagatesLocalSearchFailureWithoutCallingTmdb() {
		String name = "Jane Doe";
		RuntimeException repositoryFailure = new IllegalStateException("Local search unavailable");
		when(personRepository.getPersonByNameContainingIgnoreCaseAndLanguageId(name, LANGUAGE_ID))
			.thenThrow(repositoryFailure);

		RuntimeException result = assertThrows(
			RuntimeException.class,
			() -> personService.findPersonsByName(name, USER_ID)
		);

		assertSame(repositoryFailure, result);
		verifyNoInteractions(tmdbClient, personMapper);
	}

	private static Person createPerson(Long tmdbId, String name, String profilePath) {
		return Person.builder()
			       .tmdbId(tmdbId)
			       .name(name)
			       .profilePath(profilePath)
			       .build();
	}

	private static PersonDto createPersonDto(Long tmdbId) {
		return new PersonDto(tmdbId, "Jane Doe", null, null, null, null, null, List.of(), List.of());
	}

	private static TmdbPersonResponse createPersonResponse(Long tmdbId) {
		return new TmdbPersonResponse(tmdbId, "Jane Doe", null, null, null, null, "/jane.jpg", null, null);
	}

	private static MediaCredit createCredit(Long personTmdbId, String name, String profilePath) {
		MediaCredit credit = new MediaCredit();
		credit.setPerson(createPerson(personTmdbId, name, profilePath));
		return credit;
	}
}