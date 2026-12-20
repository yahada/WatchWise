package com.yahada.integration.tmdb.dto.person;

import java.util.List;

public record TmdbPersonCredits(
	List<TmdbPersonCreditDto> cast,
	List<TmdbPersonCreditDto> crew
) {
}
