package com.yahada.repository;

import com.yahada.entity.enums.MediaImageType;
import com.yahada.entity.enums.MediaType;
import com.yahada.entity.images.MediaImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MediaImagesRepository extends JpaRepository<MediaImage, Long> {
	List<MediaImage> getMediaImagesByTmdbIdAndMediaType(Long tmdbId, MediaType mediaType);
	List<MediaImage> getMediaImagesByTmdbIdAndMediaTypeAndImageType(Long tmdbId,
	                                                                MediaType mediaType,
	                                                                MediaImageType imageType);
}
