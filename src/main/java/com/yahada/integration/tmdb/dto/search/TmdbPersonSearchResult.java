package com.yahada.integration.tmdb.dto.search;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TmdbPersonSearchResult(
	Long id,
	String name,
	@JsonProperty("profile_path")
	String profilePath,
	@JsonProperty("known_for_department")
	String knownForDepartment
) implements SearchResult {
}
