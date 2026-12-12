package com.yahada.integration.tmdb.dto.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.yahada.integration.tmdb.dto.TmdbCredits;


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
	TmdbCredits movieCredits
) {

}
