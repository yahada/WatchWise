package com.yahada.integration.tmdb;

import com.yahada.integration.tmdb.dto.images.TmdbMovieImagesResponse;
import com.yahada.integration.tmdb.dto.images.TmdbPersonImagesResponse;
import com.yahada.integration.tmdb.dto.images.TmdbTvShowImagesResponse;
import com.yahada.integration.tmdb.dto.media.TmdbMovieResponse;
import com.yahada.integration.tmdb.dto.media.TmdbTvShowResponse;
import com.yahada.integration.tmdb.dto.person.TmdbPersonResponse;
import com.yahada.integration.tmdb.dto.search.TmdbMultiSearchResponse;
import com.yahada.integration.tmdb.exception.ForbiddenException;
import com.yahada.integration.tmdb.exception.MovieNotFoundException;
import com.yahada.integration.tmdb.exception.PersonNotFoundException;
import com.yahada.integration.tmdb.exception.TvShowNotFoundException;
import com.yahada.integration.tmdb.exception.UnauthorizedException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class TmdbClient {
	private final RestClient restClient;

	public TmdbClient(RestClient.Builder builder, TmdbConfig config) {
		this.restClient = builder
			                  .baseUrl(config.getBaseUrl())
			                  .defaultHeader("Authorization", "Bearer " + config.getApiKey())
			                  .build();
	}

	public TmdbMovieResponse getMovieResponse(Long tmdbId, String language) {
		return restClient.get()
			       .uri(uriBuilder -> uriBuilder
				                          .path("/movie/{id}")
				                          .queryParam("append_to_response", "credits,recommendations,similar")
				                          .queryParam("language", language)
				                          .build(tmdbId))
			       .retrieve()
			       .onStatus(status -> status.value() == HttpStatus.NOT_FOUND.value(), (req, resp) -> {
				       throw new MovieNotFoundException("Movie with id " + tmdbId + " is not found");
			       })
			       .onStatus(status -> status.value() == HttpStatus.UNAUTHORIZED.value(), (req, resp) -> {
				       throw new UnauthorizedException("Authorize header exception. Maybe API key problem");
			       })
			       .onStatus(status -> status.value() == HttpStatus.FORBIDDEN.value(), (req, resp) -> {
				       throw new ForbiddenException("Service is forbidden");
			       })
			       .body(TmdbMovieResponse.class);
	}

	public TmdbTvShowResponse getTvShowResponse(Long tmdbId, String language) {
		return restClient.get()
			       .uri(uriBuilder -> uriBuilder
				                          .path("/tv/{id}")
				                          .queryParam("append_to_response", "credits,recommendations,similar")
				                          .queryParam("language", language)
				                          .build(tmdbId))
			       .retrieve()
			       .onStatus(status -> status.value() == HttpStatus.NOT_FOUND.value(), (req, resp) -> {
				       throw new TvShowNotFoundException("Tv show with id " + tmdbId + " is not found");
			       })
			       .onStatus(status -> status.value() == HttpStatus.UNAUTHORIZED.value(), (req, resp) -> {
				       throw new UnauthorizedException("Authorize header exception. Maybe API key problem");
			       })
			       .onStatus(status -> status.value() == HttpStatus.FORBIDDEN.value(), (req, resp) -> {
				       throw new ForbiddenException("Service is forbidden");
			       })
			       .body(TmdbTvShowResponse.class);
	}

	public TmdbPersonResponse getPersonResponse(Long tmdbId, String language) {
		return restClient.get()
			       .uri(uriBuilder -> uriBuilder
				                          .path("/person/{id}")
				                          .queryParam("append_to_response", "movie_credits,tv_credits")
				                          .queryParam("language", language)
				                          .build(tmdbId))
			       .retrieve()
			       .onStatus(status -> status.value() == HttpStatus.NOT_FOUND.value(), (req, resp) -> {
				       throw new PersonNotFoundException("Person with id " + tmdbId + " is not found");
			       })
			       .onStatus(status -> status.value() == HttpStatus.UNAUTHORIZED.value(), (req, resp) -> {
				       throw new UnauthorizedException("Authorize header exception. Maybe API key problem");
			       })
			       .onStatus(status -> status.value() == HttpStatus.FORBIDDEN.value(), (req, resp) -> {
				       throw new ForbiddenException("Service is forbidden");
			       })
			       .body(TmdbPersonResponse.class);
	}

	public TmdbMultiSearchResponse getSearchResponse(String query, Integer page, String language) {
		return restClient.get()
			       .uri(uriBuilder -> uriBuilder
				                          .path("/search/multi")
				                          .queryParam("query", query)
				                          .queryParam("page", page)
				                          .queryParamIfPresent("language", java.util.Optional.ofNullable(language))
				                          .build())
			       .retrieve()
			       .body(TmdbMultiSearchResponse.class);
	}

	public TmdbMovieImagesResponse getMovieImagesResponse(Long tmdbId, String language) {
		return restClient.get()
			       .uri(uriBuilder -> uriBuilder
				                          .path("/movie/{id}/images")
				                          .queryParam("include_image_language", "{language}")
				                          .build(tmdbId, language + ",null"))
			       .retrieve()
			       .onStatus(status -> status.value() == HttpStatus.NOT_FOUND.value(), (req, resp) -> {
				       throw new MovieNotFoundException("Movie with id " + tmdbId + " is not found");
			       })
			       .onStatus(status -> status.value() == HttpStatus.UNAUTHORIZED.value(), (req, resp) -> {
				       throw new UnauthorizedException("Authorize header exception. Maybe API key problem");
			       })
			       .onStatus(status -> status.value() == HttpStatus.FORBIDDEN.value(), (req, resp) -> {
				       throw new ForbiddenException("Service is forbidden");
			       })
			       .body(TmdbMovieImagesResponse.class);
	}

	public TmdbTvShowImagesResponse getTvShowImagesResponse(Long tmdbId, String language) {
		return restClient.get()
			       .uri(uriBuilder -> uriBuilder
				                          .path("/tv/{id}/images")
				                          .queryParam("include_image_language", "{languages}")
				                          .build(tmdbId, language + ",null"))
			       .retrieve()
			       .onStatus(status -> status.value() == HttpStatus.NOT_FOUND.value(), (req, resp) -> {
				       throw new TvShowNotFoundException("Tv show with id " + tmdbId + " is not found");
			       })
			       .onStatus(status -> status.value() == HttpStatus.UNAUTHORIZED.value(), (req, resp) -> {
				       throw new UnauthorizedException("Authorize header exception. Maybe API key problem");
			       })
			       .onStatus(status -> status.value() == HttpStatus.FORBIDDEN.value(), (req, resp) -> {
				       throw new ForbiddenException("Service is forbidden");
			       })
			       .body(TmdbTvShowImagesResponse.class);
	}

	public TmdbPersonImagesResponse getPersonImagesResponse(Long tmdbId) {
		return restClient.get()
			       .uri(uriBuilder -> uriBuilder
				                          .path("/person/{id}/images")
				                          .build(tmdbId))
			       .retrieve()
			       .onStatus(status -> status.value() == HttpStatus.NOT_FOUND.value(), (req, resp) -> {
				       throw new PersonNotFoundException("Person with id " + tmdbId + " is not found");
			       })
			       .onStatus(status -> status.value() == HttpStatus.UNAUTHORIZED.value(), (req, resp) -> {
				       throw new UnauthorizedException("Authorize header exception. Maybe API key problem");
			       })
			       .onStatus(status -> status.value() == HttpStatus.FORBIDDEN.value(), (req, resp) -> {
				       throw new ForbiddenException("Service is forbidden");
			       })
			       .body(TmdbPersonImagesResponse.class);
	}

}
