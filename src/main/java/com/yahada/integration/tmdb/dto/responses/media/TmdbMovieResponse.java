package com.yahada.integration.tmdb.dto.responses.media;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.yahada.integration.tmdb.dto.TmdbGenre;
import com.yahada.integration.tmdb.dto.TmdbCredits;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TmdbMovieResponse(
	Long id,
	String title,
	@JsonProperty("original_title")
	String originalTitle,
	String overview,

	@JsonProperty("poster_path")
	String posterPath,

	@JsonProperty("release_date")
	String releaseDate,

	Integer runtime,

	@JsonProperty("vote_average")
	Double voteAverage,

	List<TmdbGenre> genres,

	TmdbCredits credits,

	TmdbRecommendationsResponse recommendations,

	TmdbRecommendationsResponse similar) {
}
