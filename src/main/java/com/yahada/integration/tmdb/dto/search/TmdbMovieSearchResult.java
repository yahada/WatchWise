package com.yahada.integration.tmdb.dto.search;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TmdbMovieSearchResult(
	Long id,
	String title,
	@JsonProperty("poster_path")
	String posterPath,
	@JsonProperty("vote_average")
	Double voteAverage
) implements SearchResult {}
