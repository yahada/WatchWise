package com.yahada.repository.images;

import com.yahada.entity.images.PersonImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PersonImagesRepository extends JpaRepository<PersonImage, Long> {
	List<PersonImage> findAllByTmdbId(Long tmdbId);

}
