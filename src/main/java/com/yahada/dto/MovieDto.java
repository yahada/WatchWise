package com.yahada.dto;

import java.util.List;

public record MovieDto(
	Long id,
	String title,
	String overview,
	String fullPosterUrl,
	Integer releaseYear,
	Double voteAverage,
	List<String> genreNames
//
//	boolean isInUserWatchlist,
//	Integer userPersonalRating
){
}
