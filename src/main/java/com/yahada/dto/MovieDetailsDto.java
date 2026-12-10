package com.yahada.dto;

import java.time.LocalDate;
import java.util.Set;

public record MovieDetailsDto(
	Long id,
	String title,
	String originalTitle,
	String overview,
	String fullPosterUrl,
	LocalDate releaseDate,
	Integer runtime,
	Double voteAverage,
	Set<String> genreNames
) {
}
