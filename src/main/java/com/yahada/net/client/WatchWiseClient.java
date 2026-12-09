package com.yahada.net.client;

import com.yahada.config.TmdbConfig;
import com.yahada.net.exception.MovieNotFoundException;
import com.yahada.net.exception.PersonNotFoundException;
import com.yahada.net.exception.SearchException;
import com.yahada.net.exception.TvShowNotFoundException;
import com.yahada.net.tmdb.dto.responses.TmdbMovieResponse;
import com.yahada.net.tmdb.dto.responses.TmdbMultiSearchResponse;
import com.yahada.net.tmdb.dto.responses.TmdbPersonResponse;
import com.yahada.net.tmdb.dto.responses.TmdbTvShowResponse;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class WatchWiseClient {
	private final RestClient restClient;

	public WatchWiseClient(RestClient.Builder builder, TmdbConfig config) {
		this.restClient = builder
			                  .baseUrl(config.getBaseUrl())
			                  .defaultHeader("Authorization", "Bearer " + config.getApiKey())
			                  .build();
	}

	public TmdbMovieResponse getMovieResponse(Long tmdbId) {
		return restClient.get()
			       .uri(uriBuilder -> uriBuilder
				                          .path("/movie/{id}")
				                          .queryParam("append_to_response", "credits,recommendations,similar")
				                          .build(tmdbId))
			       .retrieve()
			       .onStatus(HttpStatusCode::is4xxClientError, (req, resp) -> {
				       throw new MovieNotFoundException("Movie with id " + tmdbId + " is not found");
			       })
			       .body(TmdbMovieResponse.class);
	}

	public TmdbTvShowResponse getTvShowResponse(Long tmdbId) {
		return restClient.get()
			       .uri(uriBuilder -> uriBuilder
				                          .path("/tv/{id}")
				                          .queryParam("append_to_response", "credits,recommendations,similar")
				                          .queryParam("language", "ru-RU")
				                          .build(tmdbId))
			       .retrieve()
			       .onStatus(HttpStatusCode::is4xxClientError, (req, resp) -> {
				       throw new TvShowNotFoundException("Tv show with id " + tmdbId + " is not found");
			       })
			       .body(TmdbTvShowResponse.class);
	}

	public TmdbPersonResponse getPersonResponse(Long tmdbId) {
		return restClient.get()
			       .uri(uriBuilder -> uriBuilder
				                          .path("/person/{id}")
				                          .queryParam("append_to_response", "movie_credits")
				                          .build(tmdbId))
			       .retrieve()
			       .onStatus(HttpStatusCode::is4xxClientError, (req, resp) -> {
				       throw new PersonNotFoundException("Person with id " + tmdbId + " is not found");
			       })
			       .body(TmdbPersonResponse.class);
	}

	public TmdbMultiSearchResponse getSearchResponse(String query, Integer page) {
		return restClient.get()
			       .uri(uriBuilder -> uriBuilder
				                          .path("/search/multi")
				                          .queryParam("query", query)
				                          .queryParam("page", page)
				                          .build())
			       .retrieve()
			       .onStatus(HttpStatusCode::is4xxClientError, (req, resp) -> {
				       throw new SearchException("Search error");
			       })
			       .body(TmdbMultiSearchResponse.class);
	}

}
