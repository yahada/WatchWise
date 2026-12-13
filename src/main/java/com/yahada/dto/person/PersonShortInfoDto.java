package com.yahada.dto.person;

public record PersonShortInfoDto(
	Long tmdbId,
	String name,
	String profileUrl) {
}