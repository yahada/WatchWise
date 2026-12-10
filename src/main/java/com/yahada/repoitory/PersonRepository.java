package com.yahada.repoitory;

import com.yahada.entity.Person;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PersonRepository extends JpaRepository<Person, Long> {
	Optional<Person> findByTmdbId(Long tmdbId);
	List<Person> getPersonByNameContainingIgnoreCase(String name);
}
