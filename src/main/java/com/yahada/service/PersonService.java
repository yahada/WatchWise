package com.yahada.service;

import com.yahada.dto.person.PersonDto;
import com.yahada.dto.person.PersonShortInfoDto;
import com.yahada.entity.media.MediaCredit;
import com.yahada.entity.person.Person;
import com.yahada.entity.user.Language;
import com.yahada.entity.user.UserSettings;
import com.yahada.integration.tmdb.dto.search.TmdbPersonSearchResult;
import com.yahada.mapper.PersonMapper;
import com.yahada.integration.tmdb.TmdbClient;
import com.yahada.repository.PersonRepository;
import com.yahada.repository.UserSettingsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class PersonService {
	private final PersonRepository personRepository;
	private final UserSettingsRepository userSettingsRepository;
	private final TmdbClient tmdbClient;
	private final PersonMapper personMapper;

	public PersonService(
		PersonRepository personRepository,
		UserSettingsRepository userSettingsRepository,
		TmdbClient tmdbClient,
		PersonMapper personMapper
	) {
		this.personRepository = personRepository;
		this.userSettingsRepository = userSettingsRepository;
		this.tmdbClient = tmdbClient;
		this.personMapper = personMapper;
	}

	@Transactional
	public PersonDto getOrFetchPersonById(Long tmdbId, Long userId) {
		Language language = getUserLanguage(userId);
		Person person = personRepository
			                .findByTmdbIdAndLanguage_Id(tmdbId, language.getId())
			                .orElseGet(() -> fetchPersonFromTmdb(tmdbId, language));

		return personMapper.mapToPersonDto(person);
	}

	private Person fetchPersonFromTmdb(Long tmdbId, Language language) {
		Person person = personMapper.mapToPerson(tmdbClient.getPersonResponse(tmdbId, language.getCode()));
		person.setLanguage(language);
		return personRepository.save(person);
	}

	@Transactional
	public void ensurePeopleExistForCredits(List<MediaCredit> credits, Language language) {
		Map<Long, Person> peopleFromCredits = credits
			                                         .stream()
			                                         .map(MediaCredit::getPerson)
			                                         .filter(person -> person != null && person.getTmdbId() != null)
			                                         .collect(Collectors.toMap(
				                                         Person::getTmdbId,
				                                         person -> person,
				                                         (first, ignored) -> first,
				                                         LinkedHashMap::new
			                                         ));

		if (peopleFromCredits.isEmpty()) {
			return;
		}

		Map<Long, Person> peopleByTmdbId = personRepository
			                                   .findAllByTmdbIdInAndLanguage_Id(
				                                   peopleFromCredits.keySet(),
				                                   language.getId()
			                                   )
			                                   .stream()
			                                   .collect(Collectors.toMap(Person::getTmdbId, person -> person));

		List<Person> peopleToSave = new ArrayList<>();
		peopleFromCredits.forEach((tmdbId, personFromCredit) -> {
			Person person = peopleByTmdbId.get(tmdbId);
			if (person == null) {
				personFromCredit.setLanguage(language);
				peopleToSave.add(personFromCredit);
				peopleByTmdbId.put(tmdbId, personFromCredit);
			} else if (person.getProfilePath() == null && personFromCredit.getProfilePath() != null) {
				person.setProfilePath(personFromCredit.getProfilePath());
				peopleToSave.add(person);
			}
		});

		if (!peopleToSave.isEmpty()) {
			personRepository.saveAll(peopleToSave);
		}

		credits.forEach(credit -> {
			Person person = credit.getPerson();
			if (person != null && person.getTmdbId() != null) {
				credit.setPerson(peopleByTmdbId.get(person.getTmdbId()));
			}
		});
	}

	@Transactional
	public List<PersonShortInfoDto> findPersonsByName(String name, Long userId) {
		Language language = getUserLanguage(userId);
		List<PersonShortInfoDto> localPersons = findPersonsByNameLocally(name, language);
		if (!localPersons.isEmpty()) {
			return localPersons;
		}
		return findPersonsByNameOnTmdb(name, language);
	}

	private List<PersonShortInfoDto> findPersonsByNameLocally(String name, Language language) {
		return personRepository
			       .getPersonByNameContainingIgnoreCaseAndLanguage_Id(name, language.getId())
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

	private Language getUserLanguage(Long userId) {
		return userSettingsRepository
			       .findById(userId)
			       .map(UserSettings::getLanguage)
			       .filter(language -> language.getCode() != null && !language.getCode().isBlank())
			       .orElseThrow(() -> new IllegalArgumentException(
				       "Language settings not found for user " + userId
			       ));
	}
}
