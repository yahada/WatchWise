package com.yahada.service;

import com.yahada.dto.person.PersonDto;
import com.yahada.dto.person.PersonShortInfoDto;
import com.yahada.entity.media.MediaCredit;
import com.yahada.entity.person.Person;
import com.yahada.integration.tmdb.dto.search.TmdbPersonSearchResult;
import com.yahada.mapper.PersonMapper;
import com.yahada.integration.tmdb.TmdbClient;
import com.yahada.repository.PersonRepository;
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
	private final TmdbClient tmdbClient;
	private final PersonMapper personMapper;

	public PersonService(PersonRepository personRepository, TmdbClient tmdbClient, PersonMapper personMapper) {
		this.personRepository = personRepository;
		this.tmdbClient = tmdbClient;
		this.personMapper = personMapper;
	}

	@Transactional
	public PersonDto getOrFetchPersonById(Long tmdbId) {
		Person person = personRepository.findByTmdbId(tmdbId)
			                .orElseGet(() -> fetchPersonFromTmdb(tmdbId));

		return personMapper.mapToPersonDto(person);
	}

	private Person fetchPersonFromTmdb(Long tmdbId) {
		Person person = personMapper.mapToPerson(tmdbClient.getPersonResponse(tmdbId));
		return personRepository.save(person);
	}

	@Transactional
	public void ensurePeopleExistForCredits(List<MediaCredit> credits) {
		Map<Long, MediaCredit> creditsByTmdbId = credits
			                                         .stream()
			                                         .filter(credit -> credit.getPersonTmdbId() != null)
			                                         .collect(Collectors.toMap(
				                                         MediaCredit::getPersonTmdbId,
				                                         credit -> credit,
				                                         (first, ignored) -> first,
				                                         LinkedHashMap::new
			                                         ));

		if (creditsByTmdbId.isEmpty()) {
			return;
		}

		Map<Long, Person> peopleByTmdbId = personRepository
			                                   .findAllByTmdbIdIn(creditsByTmdbId.keySet())
			                                   .stream()
			                                   .collect(Collectors.toMap(Person::getTmdbId, person -> person));

		List<Person> peopleToSave = new ArrayList<>();
		creditsByTmdbId.forEach((tmdbId, credit) -> {
			Person person = peopleByTmdbId.get(tmdbId);
			if (person == null) {
				peopleToSave.add(personMapper.mapToPerson(credit));
			} else if (person.getProfilePath() == null && credit.getPosterPath() != null) {
				person.setProfilePath(credit.getPosterPath());
				peopleToSave.add(person);
			}
		});

		if (!peopleToSave.isEmpty()) {
			personRepository.saveAll(peopleToSave);
		}
	}

	public List<PersonShortInfoDto> findPersonsByName(String name) {
		List<PersonShortInfoDto> localPersons = findPersonsByNameLocally(name);
		if (!localPersons.isEmpty()) {
			return localPersons;
		}
		return findPersonsByNameOnTmdb(name);
	}

	private List<PersonShortInfoDto> findPersonsByNameLocally(String name) {
		return personRepository
			       .getPersonByNameContainingIgnoreCase(name)
			       .stream()
			       .map(personMapper::mapToShortInfo)
			       .toList();
	}

	private List<PersonShortInfoDto> findPersonsByNameOnTmdb(String name) {
		return tmdbClient
			       .getSearchResponse(name, 1)
			       .results()
			       .stream()
			       .filter(searchResult -> searchResult instanceof TmdbPersonSearchResult)
			       .map(person -> (TmdbPersonSearchResult) person)
			       .map(personMapper::mapToShortInfo)
			       .toList();
	}
}
