package com.yahada.dto;

import java.time.LocalDate;
import java.util.Set;

public record TvShowDetailsDto(
	Long id,
	String name,
	String originalName,
	String overview,
	String fullPosterPath,
	LocalDate firstAirDate,
	Integer numberOfSeasons,
	Integer numberOfEpisodes,
	Double voteAverage,
	Set<String> genreNames
) {
}
