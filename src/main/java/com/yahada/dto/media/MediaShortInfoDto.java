package com.yahada.dto.media;

import com.yahada.entity.enums.MediaType;

public record MediaShortInfoDto(
	Long tmdbId,
	MediaType mediaType,
	String title,
	String fullPosterUrl,
	Double voteAverage) {
}
