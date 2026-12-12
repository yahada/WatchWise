package com.yahada.dto.media;

import com.yahada.entity.enums.CreditType;

public record MediaCreditDto(
	Long tmdbId,
	String name,
	String posterUrl,
	String character,
	String job,
	CreditType creditType
) {}
