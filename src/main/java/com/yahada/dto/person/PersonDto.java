package com.yahada.dto.person;

import java.time.LocalDate;
import java.util.List;

public record PersonDto(
	Long tmdbId,
	String name,
	LocalDate birthday,
	LocalDate deathday,
	String placeOfBirth,
	String biography,
	String profileUrl,

	List<PersonCreditDto> personAsCast,
	List<PersonCreditDto> personAsCrew
) {}