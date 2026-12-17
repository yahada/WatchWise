package com.yahada.repository;

import com.yahada.entity.images.PersonImage;
import com.yahada.entity.person.Person;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface PersonImagesRepository extends JpaRepository<PersonImage, Long> {
	List<PersonImage> getPersonImagesByTmdbId(Long tmdbId);

}
