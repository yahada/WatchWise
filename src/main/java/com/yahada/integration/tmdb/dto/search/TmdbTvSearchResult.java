package com.yahada.integration.tmdb.dto.search;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TmdbTvSearchResult(
	Long id,
	String name,
	@JsonProperty("poster_path")
	String posterPath,
	@JsonProperty("vote_average")
	Double voteAverage
) implements SearchResult {
}
