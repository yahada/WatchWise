package com.yahada.integration.tmdb.dto.responses.media;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.yahada.integration.tmdb.dto.TmdbCredits;
import com.yahada.integration.tmdb.dto.TmdbGenre;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TmdbTvShowResponse(
	Long id,
	String name,

	@JsonProperty("original_name")
	String originalName,

	String overview,

	@JsonProperty("poster_path")
	String posterPath,

	@JsonProperty("first_air_date")
	String firstAirDate,

	@JsonProperty("vote_average")
	Double voteAverage,

	@JsonProperty("episode_run_time")
	List<Integer> episodeRunTime,

	@JsonProperty("number_of_seasons")
	Integer numberOfSeasons,

	@JsonProperty("number_of_episodes")
	Integer numberOfEpisodes,

	List<TmdbGenre> genres,

	TmdbCredits credits,

	TmdbRecommendationsResponse recommendations,

	TmdbRecommendationsResponse similar) {
}