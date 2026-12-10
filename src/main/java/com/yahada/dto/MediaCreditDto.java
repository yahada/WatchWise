package com.yahada.dto;

import com.yahada.entity.CreditType;

public record MediaCreditDto(
	Long tmdbId,
	String name,
	String posterUrl,
	String character,
	String job,
	CreditType creditType
) {}
