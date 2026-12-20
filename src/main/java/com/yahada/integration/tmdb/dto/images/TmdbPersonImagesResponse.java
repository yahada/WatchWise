package com.yahada.integration.tmdb.dto.images;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TmdbPersonImagesResponse(
	Long id,
	List<TmdbImage> profiles) {
}
