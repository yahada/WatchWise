package com.yahada.dto;

import com.yahada.entity.MediaType;

public record MediaShortInfoDto(
	Long tmdbId,
	MediaType mediaType,
	String title,
	String fullPosterUrl,
	Double voteAverage) {
}
