package com.yahada.integration.tmdb.dto.responses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.yahada.integration.tmdb.dto.search.SearchResult;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TmdbMultiSearchResponse(
	Integer page,

	List<SearchResult> results,

	@JsonProperty("total_pages")
	Integer totalPages,

	@JsonProperty("total_results")
	Integer totalResults
) {
}
