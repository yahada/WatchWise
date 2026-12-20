package com.yahada.repository.person;

import com.yahada.entity.person.Person;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface PersonRepository extends JpaRepository<Person, Long> {
	Optional<Person> findByTmdbIdAndLanguageId(Long tmdbId, Long languageId);

	List<Person> findAllByTmdbIdInAndLanguageId(Collection<Long> tmdbIds, Long languageId);

	List<Person> getPersonByNameContainingIgnoreCaseAndLanguageId(String name, Long languageId);
}
