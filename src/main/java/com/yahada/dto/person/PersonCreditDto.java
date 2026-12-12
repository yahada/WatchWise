package com.yahada.dto.person;

import com.yahada.entity.enums.MediaType;

public record PersonCreditDto(
	Long tmdbId,
	MediaType mediaType,
	String title,
	String posterUrl,
	String character,
	String job
) {}