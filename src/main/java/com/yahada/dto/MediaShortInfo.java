package com.yahada.dto;

import com.yahada.entity.MediaType;

public record MediaShortInfo(
	Long tmdbId,
	MediaType mediaType,
	String title,
	String fullPosterUrl,
	Double voteAverage) {
}
