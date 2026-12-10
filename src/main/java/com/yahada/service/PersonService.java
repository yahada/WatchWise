package com.yahada.service;

import com.yahada.entity.Person;
import com.yahada.mapper.MediaMapper;
import com.yahada.mapper.PersonMapper;
import com.yahada.net.client.WatchWiseClient;
import com.yahada.repoitory.GenreRepository;
import com.yahada.repoitory.MediaRepository;
import com.yahada.repoitory.PersonRepository;

public class PersonService {
	private final PersonRepository personRepository;
	private final WatchWiseClient watchWiseClient;
	private final PersonMapper personMapper;

	public PersonService(PersonRepository personRepository, WatchWiseClient watchWiseClient, PersonMapper personMapper) {
		this.personRepository = personRepository;
		this.watchWiseClient = watchWiseClient;
		this.personMapper = personMapper;
	}
}
