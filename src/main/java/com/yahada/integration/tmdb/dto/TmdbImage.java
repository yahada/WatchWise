package com.yahada.integration.tmdb.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record TmdbImage(
	@JsonProperty("file_path")
	String filePath,
	Integer height,
	Integer width) {
}
