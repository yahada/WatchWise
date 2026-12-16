package com.yahada.mapper;

import com.yahada.dto.media.MediaCreditDto;
import com.yahada.dto.media.MediaShortInfoDto;
import com.yahada.dto.media.MovieDetailsDto;
import com.yahada.dto.media.TvShowDetailsDto;
import com.yahada.entity.enums.CreditType;
import com.yahada.entity.enums.MediaType;
import com.yahada.entity.enums.RelationType;
import com.yahada.entity.media.Genre;
import com.yahada.entity.media.Media;
import com.yahada.entity.media.MediaCredit;
import com.yahada.entity.media.MediaRelation;
import com.yahada.entity.person.Person;
import com.yahada.integration.tmdb.dto.TmdbCreditItem;
import com.yahada.integration.tmdb.dto.TmdbCredits;
import com.yahada.integration.tmdb.dto.TmdbGenre;
import com.yahada.integration.tmdb.dto.TmdbRecommendationItem;
import com.yahada.integration.tmdb.dto.responses.media.TmdbMovieResponse;
import com.yahada.integration.tmdb.dto.responses.media.TmdbRecommendationsResponse;
import com.yahada.integration.tmdb.dto.responses.media.TmdbTvShowResponse;
import com.yahada.integration.tmdb.dto.search.TmdbMovieSearchResult;
import com.yahada.integration.tmdb.dto.search.TmdbPersonSearchResult;
import com.yahada.integration.tmdb.dto.search.TmdbTvSearchResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
class MediaMapperTest {

	private final String IMAGE_BASE_URL;
	private final MediaMapper mapper;

	MediaMapperTest(@Value("${tmdb.api.image-base-url}") String imageBaseUrl) {
		IMAGE_BASE_URL = imageBaseUrl;
		mapper = new MediaMapper(IMAGE_BASE_URL);
	}

	@Test
	void mapsMovieResponseToEntityWithAllMovieFieldsAndRelatedEntities() {
		TmdbMovieResponse response = new TmdbMovieResponse(
			1L,
			"Example Movie",
			"Original Movie",
			"Movie overview",
			"/movie.jpg",
			"2024-02-03",
			123,
			8.4,
			List.of(new TmdbGenre(28L, "Action"), new TmdbGenre(18L, "Drama")),
			new TmdbCredits(
				List.of(new TmdbCreditItem(101L, null, "Actor Name", "/actor.jpg", "Hero", null)),
				List.of(new TmdbCreditItem(202L, null, "Crew Name", "/crew.jpg", null, "Director"))
			),
			recommendations(
				new TmdbRecommendationItem(10L, "tv", null, null, "Recommended Show", null,
					"Show overview", "/show.jpg", 7.5),
				new TmdbRecommendationItem(11L, "unknown", "Recommended Movie", null, "Ignored Name", null,
					"Movie overview", "/recommended.jpg", 8.1)
			),
			recommendations(new TmdbRecommendationItem(20L, null, null, null, "Similar Show", null,
				"Similar overview", "/similar.jpg", 6.9))
		);

		Media media = mapper.mapToMedia(response);

		assertEquals(1L, media.getTmdbId());
		assertEquals(MediaType.MOVIE, media.getMediaType());
		assertEquals("Example Movie", media.getTitle());
		assertEquals("Original Movie", media.getOriginalTitle());
		assertEquals("Movie overview", media.getOverview());
		assertEquals("/movie.jpg", media.getPosterPath());
		assertEquals(LocalDate.of(2024, 2, 3), media.getReleaseDate());
		assertEquals(123, media.getRuntime());
		assertEquals(8.4, media.getVoteAverage());
		assertEquals(
			Set.of(28L, 18L),
			media
				.getGenres()
				.stream()
				.map(Genre::getTmdbId)
				.collect(Collectors.toSet())
		);
		assertEquals(
			Set.of("Action", "Drama"),
			media
				.getGenres()
				.stream()
				.map(Genre::getName)
				.collect(Collectors.toSet())
		);

		assertEquals(2, media.getCredits().size());
		MediaCredit cast = media.getCredits().getFirst();
		assertSame(media, cast.getMedia());
		assertNull(cast.getId());
		assertEquals(101L, cast.getPerson().getTmdbId());
		assertEquals("Actor Name", cast.getPerson().getName());
		assertEquals("/actor.jpg", cast.getPerson().getProfilePath());
		assertEquals(CreditType.CAST, cast.getCreditType());
		assertEquals(0, cast.getCreditOrder());
		assertEquals("Hero", cast.getCharacter());
		assertNull(cast.getJob());
		MediaCredit crew = media.getCredits().get(1);
		assertSame(media, crew.getMedia());
		assertEquals(CreditType.CREW, crew.getCreditType());
		assertEquals(0, crew.getCreditOrder());
		assertNull(crew.getCharacter());
		assertEquals("Director", crew.getJob());

		assertEquals(2, media.getRecommendations().size());
		assertEquals(
			List.of("Recommended Show", "Recommended Movie"),
			media
				.getRecommendations()
				.stream()
				.map(MediaRelation::getTitle)
				.toList()
		);
		assertEquals(
			List.of(MediaType.TV, MediaType.MOVIE),
			media
				.getRecommendations()
				.stream()
				.map(MediaRelation::getRelatedMediaType)
				.toList()
		);
		assertEquals(
			List.of(RelationType.RECOMMENDATION, RelationType.RECOMMENDATION),
			media
				.getRecommendations()
				.stream()
				.map(MediaRelation::getRelationType)
				.toList()
		);
		assertEquals(
			List.of(0, 1),
			media
				.getRecommendations()
				.stream()
				.map(MediaRelation::getPosition)
				.toList()
		);
		media.getRecommendations().forEach(relation -> assertSame(media, relation.getMedia()));
		MediaRelation similar = media.getSimilar().getFirst();
		assertEquals(1, media.getSimilar().size());
		assertSame(media, similar.getMedia());
		assertEquals(MediaType.MOVIE, similar.getRelatedMediaType());
		assertEquals(RelationType.SIMILAR, similar.getRelationType());
		assertEquals(0, similar.getPosition());
		assertEquals("Similar Show", similar.getTitle());
	}

	@Test
	void mapsTvResponseToEntityAndUsesTvAsUnknownRecommendationTypeFallback() {
		TmdbTvShowResponse response = new TmdbTvShowResponse(
			2L,
			"Example Show",
			"Original Show",
			"Show overview",
			"/show.jpg",
			"2020-06-07",
			9.1,
			List.of(45),
			4,
			40,
			List.of(new TmdbGenre(35L, "Comedy")),
			null,
			recommendations(
				new TmdbRecommendationItem(30L, " MOVIE ", "Recommended Movie", null, null, null,
					null, "/movie.jpg", 8.0),
				new TmdbRecommendationItem(31L, "", null, null, "Fallback Show", null,
					null, null, null)
			),
			null
		);

		Media media = mapper.mapToMedia(response);

		assertEquals(2L, media.getTmdbId());
		assertEquals(MediaType.TV, media.getMediaType());
		assertEquals("Example Show", media.getTitle());
		assertEquals("Original Show", media.getOriginalTitle());
		assertEquals("Show overview", media.getOverview());
		assertEquals("/show.jpg", media.getPosterPath());
		assertEquals(LocalDate.of(2020, 6, 7), media.getFirstAirDate());
		assertEquals(4, media.getNumberOfSeasons());
		assertEquals(40, media.getNumberOfEpisodes());
		assertEquals(9.1, media.getVoteAverage());
		assertNull(media.getRuntime());
		assertEquals(
			List.of("Comedy"),
			media
				.getGenres()
				.stream()
				.map(Genre::getName)
				.toList()
		);
		assertEquals(
			List.of(MediaType.MOVIE, MediaType.TV),
			media
				.getRecommendations()
				.stream()
				.map(MediaRelation::getRelatedMediaType)
				.toList()
		);
		assertTrue(media.getSimilar().isEmpty());
	}

	@Test
	void mapsNullOptionalMovieCollectionsToEmptyCollections() {
		TmdbMovieResponse response = new TmdbMovieResponse(
			3L, "Minimal Movie", null, null, null, null, null, null, null, null, null, null
		);

		Media media = mapper.mapToMedia(response);

		assertNull(media.getReleaseDate());
		assertTrue(media.getGenres().isEmpty());
		assertTrue(media.getCredits().isEmpty());
		assertTrue(media.getRecommendations().isEmpty());
		assertTrue(media.getSimilar().isEmpty());
	}

	@Test
	void mapsMovieAndTvEntitiesToTheirCompleteDetailsDtos() {
		Media movie = createMedia(100L, MediaType.MOVIE, "Movie", "/movie.jpg", 7.2);
		movie.setOriginalTitle("Original Movie");
		movie.setOverview("Movie overview");
		movie.setReleaseDate(LocalDate.of(2022, 3, 4));
		movie.setRuntime(110);
		movie.setGenres(Set.of(new Genre(1L, "Action"), new Genre(2L, "Drama")));
		movie.addCredit(createCredit(10L, "Crew", "/crew.jpg", CreditType.CREW, null, "Director"));
		movie.addCredit(createCredit(11L, "Cast", "/cast.jpg", CreditType.CAST, "Hero", null));
		movie.addRecommendation(createRelation(201L, MediaType.TV, "Show", "/show.jpg", 8.2, 2));
		movie.addRecommendation(createRelation(202L, MediaType.MOVIE, "Movie recommendation", null, 7.8, 0));
		movie.addSimilar(createRelation(301L, MediaType.MOVIE, "Similar later", "/later.jpg", 6.2, 1));
		movie.addSimilar(createRelation(302L, MediaType.TV, "Similar first", "/first.jpg", 8.1, 0));

		MovieDetailsDto movieDto = mapper.mapToMovieDetailsDto(movie);

		assertEquals(new MovieDetailsDto(
			100L,
			"Movie",
			"Original Movie",
			"Movie overview",
			IMAGE_BASE_URL + "/movie.jpg",
			LocalDate.of(2022, 3, 4),
			110,
			7.2,
			Set.of("Action", "Drama"),
			List.of(new MediaCreditDto(11L, "Cast", IMAGE_BASE_URL + "/cast.jpg", "Hero", null, CreditType.CAST)),
			List.of(new MediaCreditDto(10L, "Crew", IMAGE_BASE_URL + "/crew.jpg", null, "Director", CreditType.CREW)),
			List.of(
				new MediaShortInfoDto(202L, MediaType.MOVIE, "Movie recommendation", null, 7.8),
				new MediaShortInfoDto(201L, MediaType.TV, "Show", IMAGE_BASE_URL + "/show.jpg", 8.2)
			),
			List.of(
				new MediaShortInfoDto(302L, MediaType.TV, "Similar first", IMAGE_BASE_URL + "/first.jpg", 8.1),
				new MediaShortInfoDto(301L, MediaType.MOVIE, "Similar later", IMAGE_BASE_URL + "/later.jpg", 6.2)
			)
		), movieDto);

		Media tvShow = createMedia(101L, MediaType.TV, "Show", null, 8.3);
		tvShow.setOriginalTitle("Original Show");
		tvShow.setOverview("Show overview");
		tvShow.setFirstAirDate(LocalDate.of(2018, 9, 10));
		tvShow.setNumberOfSeasons(5);
		tvShow.setNumberOfEpisodes(52);
		tvShow.setGenres(Set.of(new Genre(3L, "Mystery")));
		TvShowDetailsDto tvDto = mapper.mapToTvShowDetailsDto(tvShow);

		assertEquals(new TvShowDetailsDto(
			101L, "Show", "Original Show", "Show overview", null,
			LocalDate.of(2018, 9, 10), 5, 52, 8.3, Set.of("Mystery"),
			List.of(), List.of(), List.of(), List.of()
		), tvDto);
	}

	@Test
	void mapsMediaShortInfoAndOmitsUrlWhenPosterIsMissing() {
		Media media = createMedia(5L, MediaType.TV, "Show", null, 6.5);

		assertEquals(new MediaShortInfoDto(5L, MediaType.TV, "Show", null, 6.5), mapper.mapToShortInfo(media));
	}

	@Test
	void mapsMovieAndTvSearchResultsToShortInfo() {
		assertEquals(new MediaShortInfoDto(10L, MediaType.MOVIE, "Movie", IMAGE_BASE_URL + "/movie.jpg", 7.1),
			mapper.mapToShortInfo(new TmdbMovieSearchResult(10L, "Movie", "/movie.jpg", 7.1)));
		assertEquals(new MediaShortInfoDto(11L, MediaType.TV, "Show", null, 8.2),
			mapper.mapToShortInfo(new TmdbTvSearchResult(11L, "Show", null, 8.2)));
	}

	@Test
	void rejectsPersonSearchResultWhenMappingMediaSearchResult() {
		IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
			() -> mapper.mapToShortInfo(new TmdbPersonSearchResult(12L, "Person", null, "Acting")));
		assertEquals("Unknown search result typeTmdbPersonSearchResult", exception.getMessage());
	}

	@Test
	void mapsTmdbGenresToEntitiesAndReturnsEmptySetForNullInput() {
		Set<Genre> genres = mapper.mapToMedia(new TmdbMovieResponse(
			1L, "Movie", null, null, null, null, null, null,
			List.of(new TmdbGenre(28L, "Action")), null, null, null
		)).getGenres();

		assertEquals(1, genres.size());
		Genre genre = genres.iterator().next();
		assertEquals(28L, genre.getTmdbId());
		assertEquals("Action", genre.getName());
		assertNull(genre.getId());
		assertTrue(mapper.mapToMedia(new TmdbMovieResponse(
			1L, "Movie", null, null, null, null, null, null, null, null, null, null
		)).getGenres().isEmpty());
	}

	@Test
	void extractsGenreNamesAndReturnsEmptySetForNullInput() {
		assertEquals(Set.of("Action", "Drama"),
			mapper.getGenreSet(Set.of(new Genre(1L, "Action"), new Genre(2L, "Drama"))));
		assertTrue(mapper.getGenreSet(null).isEmpty());
	}

	@Test
	void mapsCastAndCrewCreditsPreservingFieldsAndSeparateIndexes() {
		TmdbCredits credits = new TmdbCredits(
			List.of(
				new TmdbCreditItem(1L, "Title takes precedence", "Ignored name", "/first.jpg", "First role", "Ignored job"),
				new TmdbCreditItem(2L, null, "Second cast member", null, "Second role", null)
			),
			List.of(new TmdbCreditItem(3L, null, "Crew member", "/crew.jpg", "Ignored role", "Composer"))
		);

		List<MediaCredit> result = mapper.mapToCredits(credits);

		assertEquals(3, result.size());
		assertEquals(
			List.of(1L, 2L, 3L),
			result.stream().map(credit -> credit.getPerson().getTmdbId()).toList()
		);
		assertEquals(
			List.of("Title takes precedence", "Second cast member", "Crew member"),
			result.stream().map(credit -> credit.getPerson().getName()).toList()
		);
		assertEquals(
			Arrays.asList("/first.jpg", null, "/crew.jpg"),
			result.stream().map(credit -> credit.getPerson().getProfilePath()).toList()
		);
		assertEquals(
			List.of(CreditType.CAST, CreditType.CAST, CreditType.CREW),
			result
				.stream()
				.map(MediaCredit::getCreditType)
				.toList()
		);
		assertEquals(
			List.of(0, 1, 0),
			result
				.stream()
				.map(MediaCredit::getCreditOrder)
				.toList()
		);
		assertEquals(
			Arrays.asList("First role", "Second role", null),
			result
				.stream()
				.map(MediaCredit::getCharacter)
				.toList()
		);
		assertEquals(
			Arrays.asList(null, null, "Composer"),
			result
				.stream()
				.map(MediaCredit::getJob)
				.toList()
		);
		result.forEach(credit -> assertNull(credit.getMedia()));
	}

	@Test
	void returnsEmptyCreditsForNullResponseOrNullCreditLists() {
		assertTrue(mapper.mapToCredits(null).isEmpty());
		assertTrue(mapper.mapToCredits(new TmdbCredits(null, null)).isEmpty());
		assertTrue(mapper.mapToCredits(new TmdbCredits(List.of(), List.of())).isEmpty());
	}

	@Test
	void skipsCreditsWithoutPersonIdentityOrName() {
		List<MediaCredit> credits = mapper.mapToCredits(new TmdbCredits(
			Arrays.asList(
				null,
				new TmdbCreditItem(null, null, "Missing ID", null, "Role", null),
				new TmdbCreditItem(42L, null, null, null, "Role", null),
				new TmdbCreditItem(43L, null, "Actor", null, "Role", null)
			),
			List.of()
		));

		assertEquals(1, credits.size());
		assertEquals(43L, credits.getFirst().getPerson().getTmdbId());
		assertEquals("Actor", credits.getFirst().getPerson().getName());
		assertNull(credits.getFirst().getId());
	}

	@Test
	void mapsRelationsWithNormalizedMediaTypeAndFallbackForUnknownTypes() {
		List<MediaRelation> relations = mapper.mapToRelations(
			recommendations(
				new TmdbRecommendationItem(1L, " TV ", null, null, "TV result", null, null, "/tv.jpg", 7.3),
				new TmdbRecommendationItem(2L, "movie", "Movie title", null, "Ignored name", null,
					null, "/movie.jpg", 8.4),
				new TmdbRecommendationItem(3L, "unknown", "Unknown type", null, null, null, null, null, null),
				new TmdbRecommendationItem(4L, null, null, null, "Missing type", null, null, null, null)
			),
			RelationType.SIMILAR,
			MediaType.TV
		);

		assertEquals(4, relations.size());
		assertEquals(
			List.of(1L, 2L, 3L, 4L),
			relations
				.stream()
				.map(MediaRelation::getRelatedTmdbId)
				.toList()
		);
		assertEquals(
			List.of(MediaType.TV, MediaType.MOVIE, MediaType.TV, MediaType.TV),
			relations
				.stream()
				.map(MediaRelation::getRelatedMediaType)
				.toList()
		);
		assertEquals(
			List.of("TV result", "Movie title", "Unknown type", "Missing type"),
			relations
				.stream()
				.map(MediaRelation::getTitle)
				.toList()
		);
		assertEquals(
			Arrays.asList("/tv.jpg", "/movie.jpg", null, null),
			relations
				.stream()
				.map(MediaRelation::getPosterPath)
				.toList()
		);
		assertEquals(
			Arrays.asList(7.3, 8.4, null, null),
			relations
				.stream()
				.map(MediaRelation::getVoteAverage)
				.toList()
		);
		assertEquals(
			List.of(RelationType.SIMILAR, RelationType.SIMILAR, RelationType.SIMILAR, RelationType.SIMILAR),
			relations
				.stream()
				.map(MediaRelation::getRelationType)
				.toList()
		);
		assertEquals(
			List.of(0, 1, 2, 3),
			relations
				.stream()
				.map(MediaRelation::getPosition)
				.toList()
		);
		relations.forEach(relation -> assertNull(relation.getMedia()));
	}

	@Test
	void returnsEmptyRelationsForMissingResponseOrResults() {
		assertTrue(mapper.mapToRelations(null, RelationType.RECOMMENDATION, MediaType.MOVIE).isEmpty());
		assertTrue(mapper.mapToRelations(new TmdbRecommendationsResponse(1, null, 0, 0),
			RelationType.RECOMMENDATION, MediaType.MOVIE).isEmpty());
		assertTrue(mapper.mapToRelations(recommendations(), RelationType.RECOMMENDATION, MediaType.MOVIE).isEmpty());
	}

	@Test
	void mapsSingleCreditToDtoAndBuildsPosterUrlOnlyWhenPathExists() {
		MediaCredit credit = createCredit(42L, "Actor", "/actor.jpg", CreditType.CAST, "Hero", null);

		assertEquals(new MediaCreditDto(42L, "Actor", IMAGE_BASE_URL + "/actor.jpg", "Hero", null, CreditType.CAST),
			mapper.mapToCreditDto(credit));
		credit.getPerson().setProfilePath(null);
		assertNull(mapper.mapToCreditDto(credit).posterUrl());
	}

	@Test
	void mapsSingleRelationToShortInfoDto() {
		MediaRelation relation = createRelation(55L, MediaType.TV, "Show", "/show.jpg", 8.7, 0);

		assertEquals(new MediaShortInfoDto(55L, MediaType.TV, "Show", IMAGE_BASE_URL + "/show.jpg", 8.7),
			mapper.mapToShortInfo(relation));
		relation.setPosterPath(null);
		assertNull(mapper.mapToShortInfo(relation).fullPosterUrl());
	}

	@Test
	void parsesIsoDatesAndReturnsNullForAbsentOrBlankDates() {
		assertEquals(LocalDate.of(2023, 12, 31), mapper.parseDate("2023-12-31"));
		assertNull(mapper.parseDate(null));
		assertNull(mapper.parseDate(""));
		assertNull(mapper.parseDate("  "));
	}

	@Test
	void rejectsInvalidDateFormats() {
		assertThrows(DateTimeParseException.class, () -> mapper.parseDate("31-12-2023"));
	}

	private static TmdbRecommendationsResponse recommendations(TmdbRecommendationItem... items) {
		return new TmdbRecommendationsResponse(1, List.of(items), 1, items.length);
	}

	private static Media createMedia(Long tmdbId, MediaType mediaType, String title, String posterPath,
	                                 Double voteAverage) {
		return Media.builder()
			       .tmdbId(tmdbId)
			       .mediaType(mediaType)
			       .title(title)
			       .posterPath(posterPath)
			       .voteAverage(voteAverage)
			       .build();
	}

	private static MediaCredit createCredit(Long personTmdbId, String name, String posterPath,
	                                        CreditType creditType, String character, String job) {
		MediaCredit credit = new MediaCredit();
		credit.setPerson(Person.builder()
							   .tmdbId(personTmdbId)
							   .name(name)
							   .profilePath(posterPath)
							   .build());
		credit.setCreditType(creditType);
		credit.setCharacter(character);
		credit.setJob(job);
		return credit;
	}

	private static MediaRelation createRelation(Long tmdbId, MediaType mediaType, String title, String posterPath,
	                                            Double voteAverage, Integer position) {
		MediaRelation relation = new MediaRelation();
		relation.setRelatedTmdbId(tmdbId);
		relation.setRelatedMediaType(mediaType);
		relation.setTitle(title);
		relation.setPosterPath(posterPath);
		relation.setVoteAverage(voteAverage);
		relation.setPosition(position);
		return relation;
	}
}