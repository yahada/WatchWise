package com.yahada.integration.tmdb.dto.person;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;


@JsonIgnoreProperties(ignoreUnknown = true)
public record TmdbPersonResponse(
	Long id,
	String name,
	String birthday,
	String deathday,

	@JsonProperty("place_of_birth")
	String placeOfBirth,

	String biography,

	@JsonProperty("profile_path")
	String profilePath,

	@JsonProperty("movie_credits")
	TmdbPersonCredits movieCredits,

	@JsonProperty("tv_credits")
	TmdbPersonCredits tvCredits) {
}
