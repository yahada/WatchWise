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
import com.yahada.integration.tmdb.dto.search.TmdbPersonSearchResult;
import com.yahada.mapper.person.PersonMapper;
import com.yahada.repository.media.MediaRepository;
import com.yahada.repository.person.PersonRepository;
import com.yahada.service.user.UserSettingsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class PersonService {
	private final PersonRepository personRepository;
	private final MediaRepository mediaRepository;
	private final UserSettingsService userSettingsService;
	private final TmdbClient tmdbClient;
	private final PersonMapper personMapper;

	public PersonService(
		PersonRepository personRepository,
		UserSettingsService userSettingsService,
		TmdbClient tmdbClient,
		PersonMapper personMapper,
		MediaRepository mediaRepository) {
		this.personRepository = personRepository;
		this.userSettingsService = userSettingsService;
		this.tmdbClient = tmdbClient;
		this.personMapper = personMapper;
		this.mediaRepository = mediaRepository;
	}

	@Transactional
	public PersonDto getOrFetchPersonById(Long tmdbId, Long userId) {
		Language language = userSettingsService.getUserLanguage(userId);
		Person person = personRepository
			                .findByTmdbIdAndLanguageId(tmdbId, language.getId())
			                .orElse(null);

		if (person == null) {
			person = fetchPersonFromTmdb(tmdbId, language);
		} else if (person.getDetailsFetchedAt() == null) {
			TmdbPersonResponse response = tmdbClient.getPersonResponse(tmdbId, language.getCode());
			personMapper.updatePerson(person, response);
			addFilmography(person, response, language);
			person.setDetailsFetchedAt(LocalDateTime.now());
		}
		return personMapper.mapToPersonDto(person);
	}

	private Person fetchPersonFromTmdb(Long tmdbId, Language language) {
		TmdbPersonResponse response = tmdbClient.getPersonResponse(tmdbId, language.getCode());
		Person person = personMapper.mapToPerson(response);
		addFilmography(person, response, language);
		person.setLanguage(language);
		person.setDetailsFetchedAt(LocalDateTime.now());
		return personRepository.save(person);
	}

	private void addFilmography(Person person, TmdbPersonResponse response, Language language) {
		List<PersonCredit> credits = personMapper.mapToCredits(response);
		if (credits.isEmpty()) {
			return;
		}

		Set<Long> tmdbIds = credits.stream()
			.map(credit -> credit.getMedia().getTmdbId())
			.collect(Collectors.toSet());
		Map<MediaKey, Media> mediaByKey = mediaRepository.findAllByTmdbIdInAndLanguageId(tmdbIds, language.getId())
			.stream()
			.collect(Collectors.toMap(MediaKey::from, media -> media));

		for (PersonCredit credit : credits) {
			Media summary = credit.getMedia();
			Media media = mediaByKey.computeIfAbsent(MediaKey.from(summary), key -> {
				summary.setLanguage(language);
				return mediaRepository.save(summary);
			});
			credit.setMedia(media);
		}
		person.addCredits(credits);
	}

	private record MediaKey(Long tmdbId, MediaType mediaType) {
		private static MediaKey from(Media media) {
			return new MediaKey(media.getTmdbId(), media.getMediaType());
		}
	}

	@Transactional
	public void ensurePeopleExistForCredits(List<MediaCredit> credits, Language language) {
		Map<Long, Person> peopleFromCredits = extractUniquePeople(credits);

		if (peopleFromCredits.isEmpty()) {
			return;
		}

		Map<Long, Person> existingPeople = findOrCreatePeople(peopleFromCredits, language);
		assignPeopleToCredits(credits, existingPeople);
	}

	private Map<Long, Person> findOrCreatePeople(Map<Long, Person> uniquePeople, Language language) {
		Map<Long, Person> existingPeople = findExistingPeople(uniquePeople.keySet(), language);

		List<Person> peopleToSave = new ArrayList<>();

		for (Person person : uniquePeople.values()) {
			Person existing = existingPeople.get(person.getTmdbId());

			if (existing == null) {
				person.setLanguage(language);
				peopleToSave.add(person);
			}
		}

		if (!peopleToSave.isEmpty()) {
			personRepository.saveAll(peopleToSave)
				.forEach(person -> existingPeople.put(person.getTmdbId(), person));
		}

		return existingPeople;

	}

	private Map<Long, Person> extractUniquePeople(List<MediaCredit> credits) {
		return credits
			       .stream()
			       .map(MediaCredit::getPerson)
			       .filter(person -> person != null && person.getTmdbId() != null)
			       .collect(Collectors.toMap(
				       Person::getTmdbId,
				       person -> person,
				       (first, ignored) -> first,
				       LinkedHashMap::new
			       ));
	}

	private Map<Long, Person> findExistingPeople(Set<Long> ids, Language language) {
		return personRepository
			       .findAllByTmdbIdInAndLanguageId(ids, language.getId())
			       .stream()
			       .collect(Collectors.toMap(Person::getTmdbId, person -> person));
	}

	private void assignPeopleToCredits(List<MediaCredit> credits, Map<Long, Person> people) {
		for (MediaCredit credit : credits) {
			Person person = credit.getPerson();

			if (person != null && person.getTmdbId() != null) {
				credit.setPerson(people.get(person.getTmdbId()));
			}
		}
	}

	@Transactional
	public List<PersonShortInfoDto> findPersonsByName(String name, Long userId) {
		Language language = userSettingsService.getUserLanguage(userId);
		List<PersonShortInfoDto> localPersons = findPersonsByNameLocally(name, language);
		if (!localPersons.isEmpty()) {
			return localPersons;
		}
		return findPersonsByNameOnTmdb(name, language);
	}

	private List<PersonShortInfoDto> findPersonsByNameLocally(String name, Language language) {
		return personRepository
			       .getPersonByNameContainingIgnoreCaseAndLanguageId(name, language.getId())
			       .stream()
			       .map(personMapper::mapToShortInfo)
			       .toList();
	}

	private List<PersonShortInfoDto> findPersonsByNameOnTmdb(String name, Language language) {
		return tmdbClient
			       .getSearchResponse(name, 1, language.getCode())
			       .results()
			       .stream()
			       .filter(searchResult -> searchResult instanceof TmdbPersonSearchResult)
			       .map(person -> (TmdbPersonSearchResult) person)
			       .map(personMapper::mapToShortInfo)
			       .toList();
	}
}
