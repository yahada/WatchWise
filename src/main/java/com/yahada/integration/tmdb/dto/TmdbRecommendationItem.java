package com.yahada.integration.tmdb.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TmdbRecommendationItem(
	Long id,

	@JsonProperty("media_type")
	String mediaType,

	String title,
	@JsonProperty("release_date")
	String releaseDate,

	String name,
	@JsonProperty("first_air_date")
	String firstAirDate,

	String overview,
	@JsonProperty("poster_path")
	String posterPath,
	@JsonProperty("vote_average")
	Double voteAverage
) {
	public String getDisplayName() {
		return title != null ? title : name;
	}

	public String getDisplayDate() {
		return releaseDate != null ? releaseDate : firstAirDate;
	}
}