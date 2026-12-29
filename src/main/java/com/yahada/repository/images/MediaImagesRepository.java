package com.yahada.repository.images;

import com.yahada.entity.enums.MediaImageType;
import com.yahada.entity.enums.MediaType;
import com.yahada.entity.images.MediaImage;
import com.yahada.entity.user.Language;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MediaImagesRepository extends JpaRepository<MediaImage, Long> {
	List<MediaImage> getMediaImagesByTmdbIdAndMediaTypeAndLanguageId(Long tmdbId, MediaType mediaType, Long languageId);
}
