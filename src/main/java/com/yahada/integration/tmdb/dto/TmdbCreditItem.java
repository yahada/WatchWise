package com.yahada.integration.tmdb.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TmdbCreditItem(
	Long id,
	String title,
	String name,
	@JsonProperty("profile_path")
	String profilePath,
	String character,
	String job
) {
	public String getDisplayName() {
		return title != null ? title : name;
	}
}
