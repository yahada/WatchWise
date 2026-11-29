package com.yahada.dto;

public record MovieSuggestionDto(
	Long id,
	String title,
	String releaseYear,
	String posterPath,
	Double voteAverage,
	String mediaType
) {}