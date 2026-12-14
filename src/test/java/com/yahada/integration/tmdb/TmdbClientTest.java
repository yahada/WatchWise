package com.yahada.integration.tmdb;

import com.yahada.config.TmdbConfig;
import com.yahada.exception.*;
import com.yahada.integration.tmdb.dto.responses.TmdbMovieResponse;
import com.yahada.integration.tmdb.dto.responses.TmdbMultiSearchResponse;
import com.yahada.integration.tmdb.dto.responses.TmdbPersonResponse;
import com.yahada.integration.tmdb.dto.responses.TmdbTvShowResponse;
import com.yahada.integration.tmdb.dto.search.TmdbMovieSearchResult;
import com.yahada.integration.tmdb.dto.search.TmdbPersonSearchResult;
import com.yahada.integration.tmdb.dto.search.TmdbTvSearchResult;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@SpringBootTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
class TmdbClientTest {
	private static final String LANGUAGE = "en-US";
	@Autowired
	private TmdbConfig config;
	private TmdbClient tmdbClient;
	private MockRestServiceServer mockServer;

	@BeforeEach
	void beforeEach() {
		RestClient.Builder builder = RestClient.builder();
		mockServer = MockRestServiceServer.bindTo(builder).build();
		tmdbClient = new TmdbClient(builder, config);
	}

	@Test
	void whenSendMovieRequestWithCorrectIdThenGetOkayResponse() {
		mockServer
			.expect(requestTo(config.getBaseUrl()
				                  + "/movie/1?append_to_response=credits,recommendations,similar&language=" + LANGUAGE))
			.andExpect(method(HttpMethod.GET))
			.andExpect(header("Authorization", "Bearer " + config.getApiKey()))
			.andRespond(withSuccess("""
				{
				    "id": 1,
				    "title": "Test movie title 1",
				    "original_title": "Original movie title 1",
				    "overview": "Test movie overview 1",
				    "poster_path": "/movie-1.jpg",
				    "release_date": "2024-02-03",
				    "runtime": 123,
				    "vote_average": 8.4,
				    "genres": [{"id": 28, "name": "Action"}],
				    "credits": {
				        "cast": [{"id": 101, "name": "Jane Doe", "profile_path": "/jane.jpg", "character": "Hero"}],
				        "crew": [{"id": 102, "name": "John Doe", "job": "Director"}]
				    },
				    "recommendations": {
				        "page": 1,
				        "results": [{"id": 2, "media_type": "tv", "name": "Recommended Show", "first_air_date": "2020-01-02", "poster_path": "/show.jpg", "vote_average": 7.8}],
				        "total_pages": 1,
				        "total_results": 1
				    },
				    "similar": {
				        "page": 1,
				        "results": [{"id": 3, "media_type": "movie", "title": "Similar Movie", "release_date": "2021-03-04", "poster_path": "/similar.jpg", "vote_average": 6.9}],
				        "total_pages": 1,
				        "total_results": 1
				    }
				}
				""", MediaType.APPLICATION_JSON));

		TmdbMovieResponse response = tmdbClient.getMovieResponse(1L, LANGUAGE);

		assertNotNull(response);
		assertEquals(1L, response.id());
		assertEquals("Test movie title 1", response.title());
		assertEquals("Original movie title 1", response.originalTitle());
		assertEquals("Test movie overview 1", response.overview());
		assertEquals("/movie-1.jpg", response.posterPath());
		assertEquals("2024-02-03", response.releaseDate());
		assertEquals(123, response.runtime());
		assertEquals(8.4, response.voteAverage());
		assertEquals(28L, response.genres().getFirst().id());
		assertEquals("Action", response.genres().getFirst().name());
		assertEquals(101L, response.credits().cast().getFirst().id());
		assertEquals("Jane Doe", response.credits().cast().getFirst().name());
		assertEquals("/jane.jpg", response.credits().cast().getFirst().profilePath());
		assertEquals("Hero", response.credits().cast().getFirst().character());
		assertEquals("Director", response.credits().crew().getFirst().job());
		assertEquals(1, response.recommendations().page());
		assertEquals("Recommended Show", response.recommendations().results().getFirst().name());
		assertEquals("tv", response.recommendations().results().getFirst().mediaType());
		assertEquals(7.8, response.recommendations().results().getFirst().voteAverage());
		assertEquals("Similar Movie", response.similar().results().getFirst().title());
		assertEquals("2021-03-04", response.similar().results().getFirst().releaseDate());
		mockServer.verify();
	}

	@Test
	void whenSendMovieRequestWithNotCorrectIdThenThrowsAnError() {
		mockServer
			.expect(requestTo(config.getBaseUrl()
				                  + "/movie/-1?append_to_response=credits,recommendations,similar&language=" + LANGUAGE))
			.andExpect(method(HttpMethod.GET))
			.andExpect(header("Authorization", "Bearer " + config.getApiKey()))
			.andRespond(withResourceNotFound());

		assertThrows(MovieNotFoundException.class, () -> tmdbClient.getMovieResponse(-1L, LANGUAGE));
		mockServer.verify();
	}

	@Test
	void whenMovieRequestReturnsUnauthorizedThenThrowsUnauthorizedException() {
		mockServer
			.expect(requestTo(config.getBaseUrl()
				                  + "/movie/1?append_to_response=credits,recommendations,similar&language=" + LANGUAGE))
			.andExpect(method(HttpMethod.GET))
			.andExpect(header("Authorization", "Bearer " + config.getApiKey()))
			.andRespond(withStatus(HttpStatus.UNAUTHORIZED));

		assertThrows(UnauthorizedException.class, () -> tmdbClient.getMovieResponse(1L, LANGUAGE));
		mockServer.verify();
	}

	@Test
	void whenMovieRequestReturnsForbiddenThenThrowsForbiddenException() {
		mockServer
			.expect(requestTo(config.getBaseUrl()
				                  + "/movie/1?append_to_response=credits,recommendations,similar&language=" + LANGUAGE))
			.andExpect(method(HttpMethod.GET))
			.andExpect(header("Authorization", "Bearer " + config.getApiKey()))
			.andRespond(withStatus(HttpStatus.FORBIDDEN));

		assertThrows(ForbiddenException.class,
			() -> tmdbClient.getMovieResponse(1L, LANGUAGE));
		mockServer.verify();
	}

	@Test
	void whenSendTvShowRequestWithCorrectIdThenGetOkayResponse() {
		mockServer
			.expect(requestTo(config.getBaseUrl()
				                  + "/tv/1?append_to_response=credits,recommendations,similar&language=" + LANGUAGE))
			.andExpect(method(HttpMethod.GET))
			.andExpect(header("Authorization", "Bearer " + config.getApiKey()))
			.andRespond(withSuccess("""
				{
				    "id": 1,
				    "name": "Test tv show title 1",
				    "original_name": "Original tv show title 1",
				    "overview": "Test tv show overview 1",
				    "poster_path": "/tv-show-1.jpg",
				    "first_air_date": "2019-04-14",
				    "vote_average": 9.1,
				    "episode_run_time": [45, 50],
				    "number_of_seasons": 8,
				    "number_of_episodes": 73,
				    "genres": [{"id": 18, "name": "Drama"}],
				    "credits": {
				        "cast": [{"id": 201, "name": "Sam Actor", "character": "Lead"}],
				        "crew": [{"id": 202, "name": "Pat Director", "job": "Director"}]
				    },
				    "recommendations": {
				        "page": 1,
				        "results": [{"id": 4, "media_type": "movie", "title": "Recommended Movie", "release_date": "2022-05-06", "vote_average": 8.1}],
				        "total_pages": 1,
				        "total_results": 1
				    },
				    "similar": {
				        "page": 1,
				        "results": [{"id": 5, "media_type": "tv", "name": "Similar Show", "first_air_date": "2020-07-08", "vote_average": 7.7}],
				        "total_pages": 1,
				        "total_results": 1
				    }
				}
				""", MediaType.APPLICATION_JSON));

		TmdbTvShowResponse response = tmdbClient.getTvShowResponse(1L, LANGUAGE);

		assertNotNull(response);
		assertEquals(1L, response.id());
		assertEquals("Test tv show title 1", response.name());
		assertEquals("Original tv show title 1", response.originalName());
		assertEquals("Test tv show overview 1", response.overview());
		assertEquals("/tv-show-1.jpg", response.posterPath());
		assertEquals("2019-04-14", response.firstAirDate());
		assertEquals(9.1, response.voteAverage());
		assertEquals(List.of(45, 50), response.episodeRunTime());
		assertEquals(8, response.numberOfSeasons());
		assertEquals(73, response.numberOfEpisodes());
		assertEquals(18L, response.genres().getFirst().id());
		assertEquals("Drama", response.genres().getFirst().name());
		assertEquals("Lead", response.credits().cast().getFirst().character());
		assertEquals("Director", response.credits().crew().getFirst().job());
		assertEquals("Recommended Movie", response.recommendations().results().getFirst().title());
		assertEquals("movie", response.recommendations().results().getFirst().mediaType());
		assertEquals("Similar Show", response.similar().results().getFirst().name());
		assertEquals("2020-07-08", response.similar().results().getFirst().firstAirDate());
		mockServer.verify();
	}

	@Test
	void whenSendTvShowRequestWithNotCorrectIdThenThrowsAnError() {
		mockServer
			.expect(requestTo(config.getBaseUrl()
				                  + "/tv/-1?append_to_response=credits,recommendations,similar&language=" + LANGUAGE))
			.andExpect(method(HttpMethod.GET))
			.andExpect(header("Authorization", "Bearer " + config.getApiKey()))
			.andRespond(withResourceNotFound());

		assertThrows(TvShowNotFoundException.class, () -> tmdbClient.getTvShowResponse(-1L, LANGUAGE));
		mockServer.verify();
	}

	@Test
	void whenTvShowRequestReturnsUnauthorizedThenThrowsUnauthorizedException() {
		mockServer
			.expect(requestTo(config.getBaseUrl()
				                  + "/tv/1?append_to_response=credits,recommendations,similar&language=" + LANGUAGE))
			.andExpect(method(HttpMethod.GET))
			.andExpect(header("Authorization", "Bearer " + config.getApiKey()))
			.andRespond(withStatus(HttpStatus.UNAUTHORIZED));

		assertThrows(UnauthorizedException.class, () -> tmdbClient.getTvShowResponse(1L, LANGUAGE));
		mockServer.verify();
	}

	@Test
	void whenSendPersonRequestWithCorrectIdThenGetOkayResponse() {
		mockServer
			.expect(requestTo(config.getBaseUrl()
				                  + "/person/1?append_to_response=movie_credits&language=" + LANGUAGE))
			.andExpect(method(HttpMethod.GET))
			.andExpect(header("Authorization", "Bearer " + config.getApiKey()))
			.andRespond(withSuccess("""
				{
				    "id": 1,
				    "name": "Test person name 1",
				    "birthday": "1970-01-02",
				    "deathday": null,
				    "place_of_birth": "London, England",
				    "biography": "Test person biography 1",
				    "profile_path": "/person-1.jpg",
				    "movie_credits": {
				        "cast": [{"id": 301, "title": "Example Film", "character": "Supporting Role"}],
				        "crew": []
				    }
				}
				""", MediaType.APPLICATION_JSON));

		TmdbPersonResponse response = tmdbClient.getPersonResponse(1L, LANGUAGE);

		assertNotNull(response);
		assertEquals(1L, response.id());
		assertEquals("Test person name 1", response.name());
		assertEquals("1970-01-02", response.birthday());
		assertEquals("London, England", response.placeOfBirth());
		assertEquals("Test person biography 1", response.biography());
		assertEquals("/person-1.jpg", response.profilePath());
		assertEquals(301L, response.movieCredits().cast().getFirst().id());
		assertEquals("Example Film", response.movieCredits().cast().getFirst().title());

		mockServer.verify();
	}

	@Test
	void whenSendPersonWithNotCorrectIdThenThrowsAnError() {
		mockServer
			.expect(requestTo(config.getBaseUrl()
				                  + "/person/-1?append_to_response=movie_credits&language=" + LANGUAGE))
			.andExpect(method(HttpMethod.GET))
			.andExpect(header("Authorization", "Bearer " + config.getApiKey()))
			.andRespond(withResourceNotFound());

		assertThrows(PersonNotFoundException.class, () -> tmdbClient.getPersonResponse(-1L, LANGUAGE));
		mockServer.verify();
	}

	@Test
	void whenPersonRequestReturnsUnauthorizedThenThrowsUnauthorizedException() {
		mockServer
			.expect(requestTo(config.getBaseUrl()
				                  + "/person/1?append_to_response=movie_credits&language=" + LANGUAGE))
			.andExpect(method(HttpMethod.GET))
			.andExpect(header("Authorization", "Bearer " + config.getApiKey()))
			.andRespond(withStatus(HttpStatus.UNAUTHORIZED));

		assertThrows(UnauthorizedException.class, () -> tmdbClient.getPersonResponse(1L, LANGUAGE));
		mockServer.verify();
	}

	@Test
	void whenSearchQueryContainsSpecialCharactersThenQueryIsEncoded() {
		mockServer
			.expect(requestTo(config.getBaseUrl()
				                  + "/search/multi?query=Spider-Man:%20Homecoming%20%26%20Beyond&page=1&language=" + LANGUAGE))
			.andExpect(method(HttpMethod.GET))
			.andExpect(header("Authorization", "Bearer " + config.getApiKey()))
			.andRespond(withSuccess("""
				{
				    "page": 1,
				    "results": [],
				    "total_pages": 0,
				    "total_results": 0
				}
				""", MediaType.APPLICATION_JSON));

		TmdbMultiSearchResponse response = tmdbClient
			                                   .getSearchResponse("Spider-Man: Homecoming & Beyond", 1, LANGUAGE);

		assertNotNull(response);
		assertEquals(1, response.page());
		assertEquals(0, response.totalResults());
		mockServer.verify();
	}

	@Test
	void whenSendMultiSearchRequestThenReturnAllTypeResults() {
		String responseJson = """
			{
			    "page": 1,
			    "results": [
			        {
			            "id": 1,
			            "media_type": "movie",
			            "title": "The Matrix",
			            "original_title": "The Matrix",
			            "poster_path": "/matrix.jpg",
			            "vote_average": 8.2
			        },
			        {
			            "id": 12,
			            "media_type": "tv",
			            "name": "Game of Thrones",
			            "original_name": "Game of Thrones",
			            "poster_path": "/got.jpg",
			            "vote_average": 8.4
			        },
			        {
			            "id": 123,
			            "media_type": "person",
			            "name": "Keanu Reeves",
			            "profile_path": "/keanu.jpg",
			            "known_for_department": "Acting"
			        }
			    ],
			    "total_pages": 1,
			    "total_results": 3
			}
			""";

		mockServer
			.expect(requestTo(config.getBaseUrl() + "/search/multi?query=matrix&page=1"))
			.andExpect(method(HttpMethod.GET))
			.andExpect(header("Authorization", "Bearer " + config.getApiKey()))
			.andRespond(withSuccess(responseJson, MediaType.APPLICATION_JSON));

		TmdbMultiSearchResponse response = tmdbClient.getSearchResponse("matrix", 1);

		assertNotNull(response);
		assertEquals(1, response.page());
		assertEquals(1, response.totalPages());
		assertEquals(3, response.totalResults());
		assertEquals(3, response.results().size());

		assertInstanceOf(TmdbMovieSearchResult.class, response.results().get(0));
		assertInstanceOf(TmdbTvSearchResult.class, response.results().get(1));
		assertInstanceOf(TmdbPersonSearchResult.class, response.results().get(2));

		TmdbMovieSearchResult movie = (TmdbMovieSearchResult) response.results().get(0);

		assertNotNull(movie);
		assertEquals(1L, movie.id());
		assertEquals("The Matrix", movie.title());
		assertEquals("/matrix.jpg", movie.posterPath());
		assertEquals(8.2, movie.voteAverage());

		TmdbTvSearchResult tvShow = (TmdbTvSearchResult) response.results().get(1);

		assertNotNull(tvShow);
		assertEquals(12L, tvShow.id());
		assertEquals("Game of Thrones", tvShow.name());
		assertEquals("/got.jpg", tvShow.posterPath());
		assertEquals(8.4, tvShow.voteAverage());

		TmdbPersonSearchResult person = (TmdbPersonSearchResult) response.results().get(2);

		assertNotNull(person);
		assertEquals(123L, person.id());
		assertEquals("Keanu Reeves", person.name());
		assertEquals("/keanu.jpg", person.profilePath());
		assertEquals("Acting", person.knownForDepartment());

		mockServer.verify();
	}
}