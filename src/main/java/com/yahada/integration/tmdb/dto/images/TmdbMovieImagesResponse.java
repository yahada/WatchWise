package com.yahada.integration.tmdb.dto.images;

import com.yahada.entity.enums.MediaType;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TmdbMovieImagesResponse(
	Long id,
	List<TmdbImage> backdrops,
	List<TmdbImage> logos,
	List<TmdbImage> posters) {
	public static final MediaType mediaType = MediaType.MOVIE;
}
