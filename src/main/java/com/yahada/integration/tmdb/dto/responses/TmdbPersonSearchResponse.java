package com.yahada.integration.tmdb.dto.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.yahada.integration.tmdb.dto.search.TmdbPersonSearchResult;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TmdbPersonSearchResponse(
	Integer page,
	List<TmdbPersonSearchResult> results,

	@JsonProperty("total_pages")
	Integer totalPages,
	@JsonProperty("total_results")
	Integer totalResults
) {}