package com.yahada.dto;

import com.yahada.entity.MediaType;

public record PersonCreditDto(
	Long tmdbId,
	MediaType mediaType,
	String title,
	String posterUrl,
	String character,
	String job
) {}