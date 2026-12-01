package com.yahada.services;


import com.yahada.dto.MovieDto;
import com.yahada.dto.MovieShortInfoDto;
import com.yahada.net.client.WatchWiseClient;
import com.yahada.net.tmdb.dto.TmdbGenre;
import com.yahada.net.tmdb.dto.TmdbRecommendationItem;
import com.yahada.net.tmdb.dto.responses.TmdbMovieResponse;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class MovieService {
	private final WatchWiseClient client;

	public MovieService(WatchWiseClient client) {
		this.client = client;
	}

	public MovieDto getMovie(Long tmdbId) {
		TmdbMovieResponse response = client.getMovieResponse(tmdbId);

		String fullPosterUrl = "https://image.tmdb.org/t/p/w500" + response.posterPath();

		Integer releaseYear = Integer.parseInt(response.releaseDate().substring(0, 4));

		List<String> genreNames = response.genres().stream()
			                          .map(TmdbGenre::name)
			                          .toList();

		return new MovieDto(
			response.id(),
			response.title(),
			response.overview(),
			fullPosterUrl,
			releaseYear,
			response.voteAverage(),
			genreNames
		);
	}

	public MovieShortInfoDto getMovieShortInfo(Long tmdbId) {
		MovieDto movieDto = getMovie(tmdbId);

		return new MovieShortInfoDto(
			movieDto.id(),
			movieDto.title(),
			movieDto.fullPosterUrl(),
			movieDto.voteAverage()
		);
	}



}
