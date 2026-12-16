package com.yahada.integration.tmdb.dto.responses.images;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.yahada.entity.enums.MediaType;
import com.yahada.integration.tmdb.dto.TmdbImage;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TmdbMovieImagesResponse(
	Long id,
	List<TmdbImage> backdrops,
	List<TmdbImage> logos,
	List<TmdbImage> posters) {
	public static final MediaType mediaType = MediaType.MOVIE;
}
