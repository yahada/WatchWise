package com.yahada.dto.media;

import java.time.LocalDate;
import java.util.List;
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
	Set<String> genreNames,

	List<MediaCreditDto> cast,
	List<MediaCreditDto> crew,
	List<MediaShortInfoDto> recommendations,
	List<MediaShortInfoDto> similar
) {
}
