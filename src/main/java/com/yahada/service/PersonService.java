package com.yahada.service;

import com.yahada.dto.PersonDto;
import com.yahada.dto.PersonShortInfoDto;
import com.yahada.entity.MediaCredit;
import com.yahada.entity.Person;
import com.yahada.mapper.PersonMapper;
import com.yahada.net.client.WatchWiseClient;
import com.yahada.repoitory.PersonRepository;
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
	private final WatchWiseClient watchWiseClient;
	private final PersonMapper personMapper;

	public PersonService(PersonRepository personRepository, WatchWiseClient watchWiseClient, PersonMapper personMapper) {
		this.personRepository = personRepository;
		this.watchWiseClient = watchWiseClient;
		this.personMapper = personMapper;
	}

	@Transactional
	public PersonDto getOrFetchPersonById(Long tmdbId) {
		Person person = personRepository.findByTmdbId(tmdbId)
			.orElseGet(() -> fetchPersonFromTmdb(tmdbId));
		return personMapper.mapToPersonDto(person);
	}

	private Person fetchPersonFromTmdb(Long tmdbId) {
		Person person = personMapper.mapToPerson(watchWiseClient.getPersonResponse(tmdbId));
		return personRepository.save(person);
	}

	@Transactional
	public void ensurePeopleExistForCredits(List<MediaCredit> credits) {
		Map<Long, MediaCredit> creditsByTmdbId = credits.stream()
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

		Map<Long, Person> peopleByTmdbId = personRepository.findAllByTmdbIdIn(creditsByTmdbId.keySet())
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
		return personRepository.getPersonByNameContainingIgnoreCase(name)
			       .stream()
			       .map(personMapper::mapToShortInfo)
			       .toList();
	}

	private List<PersonShortInfoDto> findPersonsByNameOnTmdb(String name) {
		return watchWiseClient.getPersonSearchResponse(name, 1)
			       .results()
			       .stream()
			       .map(personMapper::mapToShortInfo)
			       .toList();
	}
}
