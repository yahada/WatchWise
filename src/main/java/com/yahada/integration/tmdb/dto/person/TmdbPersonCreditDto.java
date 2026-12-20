package com.yahada.integration.tmdb.dto.person;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TmdbPersonCreditDto(
	Long id,
	String title,
	String name,
	@JsonProperty("poster_path")
	String posterPath,
	String character,
	String job
) {
	public String displayTitle() {
		return title == null || title.isBlank() ? name : title;
	}
}
