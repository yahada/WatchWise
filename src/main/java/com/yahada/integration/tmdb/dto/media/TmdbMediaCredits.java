package com.yahada.integration.tmdb.dto.media;

import java.util.List;

public record TmdbMediaCredits(
	List<TmdbMediaCreditItem> cast,
	List<TmdbMediaCreditItem> crew) {
}
