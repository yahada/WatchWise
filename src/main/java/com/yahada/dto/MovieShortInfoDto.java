package com.yahada.dto;

public record MovieShortInfoDto(
	Long id,
	String title,
	String fullPosterUrl,
	Double voteAverage) {
}
