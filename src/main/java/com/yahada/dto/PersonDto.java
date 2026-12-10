package com.yahada.dto;

import com.yahada.entity.MediaCredit;

import java.time.LocalDate;
import java.util.List;

public record PersonDto(
	Long tmdbId,
	String name,
	LocalDate birthday,
	LocalDate deathday,
	String placeOfBirth,
	String biography,
	String profilePath,

	List<MediaCreditDto> personAsCast,
	List<MediaCreditDto> personAsCrew
) {}