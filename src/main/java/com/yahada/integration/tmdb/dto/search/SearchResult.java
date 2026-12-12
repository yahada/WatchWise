package com.yahada.integration.tmdb.dto.search;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(
	use = JsonTypeInfo.Id.NAME,
	include = JsonTypeInfo.As.PROPERTY,
	property = "media_type"
)

@JsonSubTypes({
	@JsonSubTypes.Type(value = TmdbMovieSearchResult.class, name = "movie"),
	@JsonSubTypes.Type(value = TmdbTvSearchResult.class, name = "tv"),
	@JsonSubTypes.Type(value = TmdbPersonSearchResult.class, name = "person")
})

public sealed interface SearchResult permits TmdbMovieSearchResult, TmdbTvSearchResult, TmdbPersonSearchResult {
	Long id();
}
