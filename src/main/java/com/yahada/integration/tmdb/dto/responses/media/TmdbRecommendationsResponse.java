package com.yahada.integration.tmdb.dto.responses.media;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.yahada.integration.tmdb.dto.TmdbRecommendationItem;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TmdbRecommendationsResponse(
	Integer page,
	List<TmdbRecommendationItem> results,
	@JsonProperty("total_pages")
	Integer totalPages,
	@JsonProperty("total_results")
	Integer totalResults) {
}