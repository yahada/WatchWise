package com.yahada.repository;

import com.yahada.entity.person.Person;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface PersonRepository extends JpaRepository<Person, Long> {
	Optional<Person> findByTmdbId(Long tmdbId);

	List<Person> findAllByTmdbIdIn(Collection<Long> tmdbIds);

	List<Person> getPersonByNameContainingIgnoreCase(String name);
}
