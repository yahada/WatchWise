package com.yahada.dto.media;

import java.time.LocalDate;
import java.util.List;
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
	Set<String> genreNames,

	List<MediaCreditDto> cast,
	List<MediaCreditDto> crew,
	List<MediaShortInfoDto> recommendations,
	List<MediaShortInfoDto> similar
) {}
