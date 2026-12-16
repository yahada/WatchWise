package com.yahada.integration.tmdb.dto.responses.images;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.yahada.integration.tmdb.dto.TmdbImage;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TmdbPersonImagesResponse(
	Long id,
	List<TmdbImage> profiles) {
}
