package com.yahada.integration.tmdb;

import com.yahada.config.TmdbConfig;
import com.yahada.exception.MovieNotFoundException;
import com.yahada.exception.PersonNotFoundException;
import com.yahada.exception.TvShowNotFoundException;
import com.yahada.integration.tmdb.dto.responses.TmdbMovieResponse;
import com.yahada.integration.tmdb.dto.responses.TmdbMultiSearchResponse;
import com.yahada.integration.tmdb.dto.responses.TmdbPersonResponse;
import com.yahada.integration.tmdb.dto.responses.TmdbTvShowResponse;
import com.yahada.integration.tmdb.dto.search.TmdbMovieSearchResult;
import com.yahada.integration.tmdb.dto.search.TmdbPersonSearchResult;
import com.yahada.integration.tmdb.dto.search.TmdbTvSearchResult;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;

@SpringBootTest
class TmdbClientTest {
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
			.expect(requestTo(config.getBaseUrl() + "/movie/1?append_to_response=credits,recommendations,similar"))
			.andExpect(method(HttpMethod.GET))
			.andExpect(header("Authorization", "Bearer " + config.getApiKey()))
			.andRespond(withSuccess("""
				{
				    "id": 1,
				    "title": "Test movie title 1",
				    "overview": "Test movie overview 1"
				}
				""", MediaType.APPLICATION_JSON));

		TmdbMovieResponse response = tmdbClient.getMovieResponse(1L);

		assertNotNull(response);
		assertEquals(1L, response.id());
		assertEquals("Test movie title 1", response.title());
		assertEquals("Test movie overview 1", response.overview());
		assertNull(response.originalTitle());
		assertNull(response.posterPath());
		assertNull(response.releaseDate());
		assertNull(response.runtime());
		assertNull(response.voteAverage());
		assertNull(response.genres());
		assertNull(response.credits());
		assertNull(response.recommendations());
		assertNull(response.similar());
		mockServer.verify();
	}

	@Test
	void whenSendMovieRequestWithNotCorrectIdThenThrowsAnError() {
		mockServer
			.expect(requestTo(config.getBaseUrl() + "/movie/-1?append_to_response=credits,recommendations,similar"))
			.andExpect(method(HttpMethod.GET))
			.andExpect(header("Authorization", "Bearer " + config.getApiKey()))
			.andRespond(withResourceNotFound());

		Assertions.assertThrows(MovieNotFoundException.class, () -> tmdbClient.getMovieResponse(-1L));
		mockServer.verify();
	}

	@Test
	void whenSendTvShowRequestWithCorrectIdThenGetOkayResponse() {
		mockServer
			.expect(requestTo(config.getBaseUrl() + "/tv/1?append_to_response=credits,recommendations,similar"))
			.andExpect(method(HttpMethod.GET))
			.andExpect(header("Authorization", "Bearer " + config.getApiKey()))
			.andRespond(withSuccess("""
				{
				    "id": 1,
				    "name": "Test tv show title 1",
				    "overview": "Test tv show overview 1"
				}
				""", MediaType.APPLICATION_JSON));

		TmdbTvShowResponse response = tmdbClient.getTvShowResponse(1L);

		assertNotNull(response);
		assertEquals(1L, response.id());
		assertEquals("Test tv show title 1", response.name());
		assertEquals("Test tv show overview 1", response.overview());
		assertNull(response.originalName());
		assertNull(response.posterPath());
		assertNull(response.firstAirDate());
		assertNull(response.voteAverage());
		assertNull(response.episodeRunTime());
		assertNull(response.numberOfSeasons());
		assertNull(response.numberOfEpisodes());
		assertNull(response.genres());
		assertNull(response.credits());
		assertNull(response.recommendations());
		assertNull(response.similar());
		mockServer.verify();
	}

	@Test
	void whenSendTvShowRequestWithNotCorrectIdThenThrowsAnError() {
		mockServer
			.expect(requestTo(config.getBaseUrl() + "/tv/-1?append_to_response=credits,recommendations,similar"))
			.andExpect(method(HttpMethod.GET))
			.andExpect(header("Authorization", "Bearer " + config.getApiKey()))
			.andRespond(withResourceNotFound());

		Assertions.assertThrows(TvShowNotFoundException.class, () -> tmdbClient.getTvShowResponse(-1L));
		mockServer.verify();
	}

	@Test
	void whenSendPersonRequestWithCorrectIdThenGetOkayResponse() {
		mockServer
			.expect(requestTo(config.getBaseUrl() + "/person/1?append_to_response=movie_credits"))
			.andExpect(method(HttpMethod.GET))
			.andExpect(header("Authorization", "Bearer " + config.getApiKey()))
			.andRespond(withSuccess("""
				{
				    "id": 1,
				    "name": "Test person name 1",
				    "biography": "Test person biography 1"
				}
				""", MediaType.APPLICATION_JSON));

		TmdbPersonResponse response = tmdbClient.getPersonResponse(1L);

		assertNotNull(response);
		assertEquals(1L, response.id());
		assertEquals("Test person name 1", response.name());
		assertEquals("Test person biography 1", response.biography());

		mockServer.verify();
	}

	@Test
	void whenSendPersonWithNotCorrectIdThenThrowsAnError() {
		mockServer
			.expect(requestTo(config.getBaseUrl() + "/person/-1?append_to_response=movie_credits"))
			.andExpect(method(HttpMethod.GET))
			.andExpect(header("Authorization", "Bearer " + config.getApiKey()))
			.andRespond(withResourceNotFound());

		Assertions.assertThrows(PersonNotFoundException.class, () -> tmdbClient.getPersonResponse(-1L));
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