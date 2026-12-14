package com.yahada.service;

import com.yahada.dto.person.PersonDto;
import com.yahada.dto.person.PersonShortInfoDto;
import com.yahada.entity.media.MediaCredit;
import com.yahada.entity.person.Person;
import com.yahada.integration.tmdb.TmdbClient;
import com.yahada.integration.tmdb.dto.responses.TmdbMultiSearchResponse;
import com.yahada.integration.tmdb.dto.responses.TmdbPersonResponse;
import com.yahada.integration.tmdb.dto.search.TmdbMovieSearchResult;
import com.yahada.integration.tmdb.dto.search.TmdbPersonSearchResult;
import com.yahada.integration.tmdb.dto.search.TmdbTvSearchResult;
import com.yahada.mapper.PersonMapper;
import com.yahada.repository.PersonRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
	private PersonRepository personRepository;
	private TmdbClient tmdbClient;
	private PersonMapper personMapper;
	private PersonService personService;

	@BeforeEach
	void setUp() {
		personRepository = mock(PersonRepository.class);
		tmdbClient = mock(TmdbClient.class);
		personMapper = mock(PersonMapper.class);

		personService = new PersonService(personRepository, tmdbClient, personMapper);
	}

	@Test
	void returnsCachedPersonWithoutCallingTmdbOrSaving() {
		Long tmdbId = 42L;
		Person person = createPerson(tmdbId, "Jane Doe", "/jane.jpg");
		PersonDto expectedDto = createPersonDto(tmdbId);

		when(personRepository.findByTmdbId(tmdbId)).thenReturn(Optional.of(person));
		when(personMapper.mapToPersonDto(person)).thenReturn(expectedDto);

		PersonDto result = personService.getOrFetchPersonById(tmdbId);

		assertSame(expectedDto, result);
		verify(personRepository).findByTmdbId(tmdbId);
		verify(personMapper).mapToPersonDto(person);
		verify(tmdbClient, never()).getPersonResponse(tmdbId);
		verify(personRepository, never()).save(any(Person.class));
	}

	@Test
	void fetchesMapsAndSavesPersonWhenCacheMisses() {
		Long tmdbId = 42L;
		TmdbPersonResponse response = createPersonResponse(tmdbId);
		Person mappedPerson = createPerson(tmdbId, "Jane Doe", "/jane.jpg");
		Person savedPerson = createPerson(tmdbId, "Jane Doe", "/jane.jpg");
		PersonDto expectedDto = createPersonDto(tmdbId);

		when(personRepository.findByTmdbId(tmdbId)).thenReturn(Optional.empty());
		when(tmdbClient.getPersonResponse(tmdbId)).thenReturn(response);
		when(personMapper.mapToPerson(response)).thenReturn(mappedPerson);
		when(personRepository.save(mappedPerson)).thenReturn(savedPerson);
		when(personMapper.mapToPersonDto(savedPerson)).thenReturn(expectedDto);

		PersonDto result = personService.getOrFetchPersonById(tmdbId);

		assertSame(expectedDto, result);
		verify(tmdbClient).getPersonResponse(tmdbId);
		verify(personMapper).mapToPerson(response);
		verify(personRepository).save(mappedPerson);
		verify(personMapper).mapToPersonDto(savedPerson);
	}

	@Test
	void propagatesTmdbFailureWithoutMappingOrSavingPerson() {
		Long tmdbId = 42L;
		RuntimeException tmdbFailure = new IllegalStateException("TMDB unavailable");

		when(personRepository.findByTmdbId(tmdbId)).thenReturn(Optional.empty());
		when(tmdbClient.getPersonResponse(tmdbId)).thenThrow(tmdbFailure);

		RuntimeException result = assertThrows(
			RuntimeException.class,
			() -> personService.getOrFetchPersonById(tmdbId)
		);

		assertSame(tmdbFailure, result);
		verify(tmdbClient).getPersonResponse(tmdbId);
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

		when(personRepository.findByTmdbId(tmdbId)).thenReturn(Optional.empty());
		when(tmdbClient.getPersonResponse(tmdbId)).thenReturn(response);
		when(personMapper.mapToPerson(response)).thenReturn(person);
		when(personRepository.save(person)).thenThrow(saveFailure);

		RuntimeException result = assertThrows(
			RuntimeException.class,
			() -> personService.getOrFetchPersonById(tmdbId)
		);

		assertSame(saveFailure, result);
		verify(personMapper, never()).mapToPersonDto(any(Person.class));
	}

	@Test
	void propagatesPersonMappingFailureWithoutSaving() {
		Long tmdbId = 42L;
		TmdbPersonResponse response = createPersonResponse(tmdbId);
		RuntimeException mappingFailure = new IllegalArgumentException("Invalid person profile");

		when(personRepository.findByTmdbId(tmdbId)).thenReturn(Optional.empty());
		when(tmdbClient.getPersonResponse(tmdbId)).thenReturn(response);
		when(personMapper.mapToPerson(response)).thenThrow(mappingFailure);

		RuntimeException result = assertThrows(
			RuntimeException.class,
			() -> personService.getOrFetchPersonById(tmdbId)
		);

		assertSame(mappingFailure, result);
		verify(personRepository, never()).save(any(Person.class));
		verify(personMapper, never()).mapToPersonDto(any(Person.class));
	}

	@Test
	void skipsCreditLookupWhenCreditsAreEmptyOrHaveNoPersonIds() {
		MediaCredit withoutPersonId = createCredit(null, "Unknown Person", "/unknown.jpg");

		personService.ensurePeopleExistForCredits(List.of());
		personService.ensurePeopleExistForCredits(List.of(withoutPersonId));

		verifyNoInteractions(personRepository, personMapper);
	}

	@Test
	void createsEachMissingPersonOnceUsingTheFirstCreditForDuplicateTmdbIds() {
		MediaCredit firstCredit = createCredit(10L, "First Name", "/first.jpg");
		MediaCredit duplicateCredit = createCredit(10L, "Duplicate Name", "/duplicate.jpg");
		MediaCredit anotherCredit = createCredit(20L, "Second Name", "/second.jpg");
		Person firstPerson = createPerson(10L, "First Name", "/first.jpg");
		Person secondPerson = createPerson(20L, "Second Name", "/second.jpg");

		when(personRepository.findAllByTmdbIdIn(any())).thenReturn(List.of());
		when(personMapper.mapToPerson(firstCredit)).thenReturn(firstPerson);
		when(personMapper.mapToPerson(anotherCredit)).thenReturn(secondPerson);

		personService.ensurePeopleExistForCredits(List.of(
			firstCredit,
			duplicateCredit,
			createCredit(null, "No ID", null),
			anotherCredit
		));

		verify(personRepository).findAllByTmdbIdIn(eq(Set.of(10L, 20L)));
		verify(personMapper).mapToPerson(firstCredit);
		verify(personMapper, never()).mapToPerson(duplicateCredit);
		verify(personMapper).mapToPerson(anotherCredit);
		verify(personRepository).saveAll(List.of(firstPerson, secondPerson));
	}

	@Test
	void updatesOnlyMissingProfilePathsForExistingPeople() {
		MediaCredit creditWithProfile = createCredit(10L, "Existing Name", "/new-profile.jpg");
		MediaCredit creditWithoutProfile = createCredit(20L, "No Profile", null);
		MediaCredit creditWithExistingProfile = createCredit(30L, "Has Profile", "/credit.jpg");
		Person personToUpdate = createPerson(10L, "Existing Name", null);
		Person personWithoutProfile = createPerson(20L, "No Profile", null);
		Person personWithProfile = createPerson(30L, "Has Profile", "/stored-profile.jpg");

		when(personRepository.findAllByTmdbIdIn(any()))
			.thenReturn(List.of(personToUpdate, personWithoutProfile, personWithProfile));

		personService.ensurePeopleExistForCredits(List.of(
			creditWithProfile,
			creditWithoutProfile,
			creditWithExistingProfile
		));

		assertEquals("/new-profile.jpg", personToUpdate.getProfilePath());
		assertEquals("/stored-profile.jpg", personWithProfile.getProfilePath());
		verify(personRepository).saveAll(List.of(personToUpdate));
		verifyNoInteractions(personMapper);
	}

	@Test
	void doesNotSaveOrMapWhenExistingProfilesDoNotNeedUpdating() {
		MediaCredit credit = createCredit(10L, "Stored Person", "/credit.jpg");
		Person person = createPerson(10L, "Stored Person", "/stored.jpg");

		when(personRepository.findAllByTmdbIdIn(any())).thenReturn(List.of(person));

		personService.ensurePeopleExistForCredits(List.of(credit));

		verify(personRepository, never()).saveAll(any());
		verifyNoInteractions(personMapper);
	}

	@Test
	void propagatesCreditPersonLookupFailureWithoutMappingOrSaving() {
		MediaCredit credit = createCredit(10L, "Person", "/person.jpg");
		RuntimeException lookupFailure = new IllegalStateException("Could not load people");

		when(personRepository.findAllByTmdbIdIn(any())).thenThrow(lookupFailure);

		RuntimeException result = assertThrows(
			RuntimeException.class,
			() -> personService.ensurePeopleExistForCredits(List.of(credit))
		);

		assertSame(lookupFailure, result);
		verify(personRepository, never()).saveAll(any());
		verifyNoInteractions(personMapper);
	}

	@Test
	void propagatesCreditPersonSaveFailure() {
		MediaCredit credit = createCredit(10L, "Person", "/person.jpg");
		Person person = createPerson(10L, "Person", "/person.jpg");
		RuntimeException saveFailure = new IllegalStateException("Could not save people");

		when(personRepository.findAllByTmdbIdIn(any())).thenReturn(List.of());
		when(personMapper.mapToPerson(credit)).thenReturn(person);
		when(personRepository.saveAll(List.of(person))).thenThrow(saveFailure);

		RuntimeException result = assertThrows(
			RuntimeException.class,
			() -> personService.ensurePeopleExistForCredits(List.of(credit))
		);

		assertSame(saveFailure, result);
		verify(personMapper).mapToPerson(credit);
		verify(personRepository).saveAll(List.of(person));
	}

	@Test
	void findsPeopleLocallyAndDoesNotCallTmdbWhenLocalMatchesExist() {
		String name = "Jane";
		Person firstPerson = createPerson(10L, "Jane Doe", "/jane.jpg");
		Person secondPerson = createPerson(20L, "Jane Smith", null);
		PersonShortInfoDto firstDto = new PersonShortInfoDto(10L, "Jane Doe", "https://images/jane.jpg");
		PersonShortInfoDto secondDto = new PersonShortInfoDto(20L, "Jane Smith", null);

		when(personRepository.getPersonByNameContainingIgnoreCase(name))
			.thenReturn(List.of(firstPerson, secondPerson));
		when(personMapper.mapToShortInfo(firstPerson)).thenReturn(firstDto);
		when(personMapper.mapToShortInfo(secondPerson)).thenReturn(secondDto);

		List<PersonShortInfoDto> result = personService.findPersonsByName(name);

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

		when(personRepository.getPersonByNameContainingIgnoreCase(name)).thenReturn(List.of());
		when(tmdbClient.getSearchResponse(name, 1)).thenReturn(searchResponse);
		when(personMapper.mapToShortInfo(firstResult)).thenReturn(firstDto);
		when(personMapper.mapToShortInfo(secondResult)).thenReturn(secondDto);

		List<PersonShortInfoDto> result = personService.findPersonsByName(name);

		assertEquals(List.of(firstDto, secondDto), result);
		verify(tmdbClient).getSearchResponse(name, 1);
		verify(personMapper).mapToShortInfo(firstResult);
		verify(personMapper).mapToShortInfo(secondResult);
		verify(personRepository, never()).save(any(Person.class));
	}

	@Test
	void returnsEmptyListWhenLocalAndTmdbSearchHaveNoResults() {
		String name = "Unknown";
		when(personRepository.getPersonByNameContainingIgnoreCase(name)).thenReturn(List.of());
		when(tmdbClient.getSearchResponse(name, 1))
			.thenReturn(new TmdbMultiSearchResponse(1, List.of(), 0, 0));

		List<PersonShortInfoDto> result = personService.findPersonsByName(name);

		assertEquals(List.of(), result);
		verify(tmdbClient).getSearchResponse(name, 1);
		verifyNoInteractions(personMapper);
	}

	@Test
	void propagatesTmdbSearchFailureWhenLocalSearchHasNoResults() {
		String name = "Jane Doe";
		RuntimeException searchFailure = new IllegalStateException("TMDB search unavailable");
		when(personRepository.getPersonByNameContainingIgnoreCase(name)).thenReturn(List.of());
		when(tmdbClient.getSearchResponse(name, 1)).thenThrow(searchFailure);

		RuntimeException result = assertThrows(
			RuntimeException.class,
			() -> personService.findPersonsByName(name)
		);

		assertSame(searchFailure, result);
		verifyNoInteractions(personMapper);
	}

	@Test
	void propagatesLocalSearchFailureWithoutCallingTmdb() {
		String name = "Jane Doe";
		RuntimeException repositoryFailure = new IllegalStateException("Local search unavailable");
		when(personRepository.getPersonByNameContainingIgnoreCase(name)).thenThrow(repositoryFailure);

		RuntimeException result = assertThrows(
			RuntimeException.class,
			() -> personService.findPersonsByName(name)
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
		return new TmdbPersonResponse(tmdbId, "Jane Doe", null, null, null, null, "/jane.jpg", null);
	}

	private static MediaCredit createCredit(Long personTmdbId, String name, String profilePath) {
		MediaCredit credit = new MediaCredit();
		credit.setPersonTmdbId(personTmdbId);
		credit.setName(name);
		credit.setPosterPath(profilePath);
		return credit;
	}
}