package com.yahada.service.media;

import com.yahada.dto.media.MediaShortInfoDto;
import com.yahada.dto.media.MovieDetailsDto;
import com.yahada.dto.media.TvShowDetailsDto;
import com.yahada.entity.enums.MediaType;
import com.yahada.entity.media.Genre;
import com.yahada.entity.media.Media;
import com.yahada.entity.media.MediaCredit;
import com.yahada.entity.user.Language;
import com.yahada.integration.tmdb.TmdbClient;
import com.yahada.integration.tmdb.dto.media.TmdbMovieResponse;
import com.yahada.integration.tmdb.dto.media.TmdbTvShowResponse;
import com.yahada.integration.tmdb.dto.search.TmdbMovieSearchResult;
import com.yahada.integration.tmdb.dto.search.TmdbMultiSearchResponse;
import com.yahada.integration.tmdb.dto.search.TmdbPersonSearchResult;
import com.yahada.integration.tmdb.dto.search.TmdbTvSearchResult;
import com.yahada.mapper.media.MediaMapper;
import com.yahada.repository.media.GenreRepository;
import com.yahada.repository.media.MediaRepository;
import com.yahada.service.person.PersonService;
import com.yahada.service.user.UserSettingsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MediaServiceTest {
	private static final Long USERId = 101L;
	private static final Long LANGUAGEId = 1L;
	private static final String LANGUAGE = "en-US";

	private MediaRepository mediaRepository;
	private GenreRepository genreRepository;
	private UserSettingsService userSettingsService;
	private PersonService personService;
	private TmdbClient tmdbClient;
	private MediaMapper mediaMapper;
	private MediaService mediaService;

	@BeforeEach
	void setUp() {
		mediaRepository = mock(MediaRepository.class);
		genreRepository = mock(GenreRepository.class);
		userSettingsService = mock(UserSettingsService.class);
		personService = mock(PersonService.class);
		tmdbClient = mock(TmdbClient.class);
		mediaMapper = mock(MediaMapper.class);

		mediaService = new MediaService(
			mediaRepository,
			genreRepository,
			userSettingsService,
			personService,
			tmdbClient,
			mediaMapper
		);

		when(userSettingsService.getUserLanguage(USERId)).thenReturn(new Language(LANGUAGEId, LANGUAGE));
	}

	@Test
	void returnsCachedMovieWithoutCallingTmdbOrSavingAgain() {
		Long tmdbId = 1L;
		Media movie = createMedia(tmdbId, MediaType.MOVIE, "Test movie");
		MovieDetailsDto expectedDto = createMovieDetailsDto(tmdbId);

		when(mediaRepository.findByTmdbIdAndMediaTypeAndLanguageId(tmdbId, MediaType.MOVIE, LANGUAGEId))
			.thenReturn(Optional.of(movie));
		when(mediaMapper.mapToMovieDetailsDto(movie)).thenReturn(expectedDto);

		MovieDetailsDto result = mediaService.getOrFetchMovieById(tmdbId, USERId);

		assertSame(expectedDto, result);
		verify(tmdbClient, never()).getMovieResponse(tmdbId, LANGUAGE);
		verify(mediaRepository, never()).save(movie);
		verify(mediaMapper).mapToMovieDetailsDto(movie);
	}

	@Test
	void fillsExistingMovieSummaryAndReusesItOnTheNextRequest() {
		Long tmdbId = 1L;
		Media movie = createMedia(tmdbId, MediaType.MOVIE, "Test movie");
		movie.setId(100L);
		movie.setDetailsFetchedAt(null);
		TmdbMovieResponse response = createMovieResponse(tmdbId);
		MovieDetailsDto expectedDto = createMovieDetailsDto(tmdbId);

		when(mediaRepository.findByTmdbIdAndMediaTypeAndLanguageId(tmdbId, MediaType.MOVIE, LANGUAGEId))
			.thenReturn(Optional.of(movie));
		when(tmdbClient.getMovieResponse(tmdbId, LANGUAGE)).thenReturn(response);
		when(mediaRepository.save(movie)).thenReturn(movie);
		when(mediaMapper.mapToMovieDetailsDto(movie)).thenReturn(expectedDto);

		assertSame(expectedDto, mediaService.getOrFetchMovieById(tmdbId, USERId));
		assertSame(expectedDto, mediaService.getOrFetchMovieById(tmdbId, USERId));

		assertEquals(100L, movie.getId());
		assertNotNull(movie.getDetailsFetchedAt());
		verify(mediaMapper).updateMedia(movie, response);
		verify(mediaRepository).save(movie);
		verify(tmdbClient).getMovieResponse(tmdbId, LANGUAGE);
	}

	@Test
	void fetchesMovieOnlyOnceAndReturnsItFromCacheOnTheNextRequest() {
		Long tmdbId = 1L;
		TmdbMovieResponse tmdbResponse = createMovieResponse(tmdbId);
		Media movie = createMedia(tmdbId, MediaType.MOVIE, "Test movie");
		MovieDetailsDto expectedDto = createMovieDetailsDto(tmdbId);

		when(mediaRepository.findByTmdbIdAndMediaTypeAndLanguageId(tmdbId, MediaType.MOVIE, LANGUAGEId))
			.thenReturn(Optional.empty())
			.thenReturn(Optional.of(movie));
		when(tmdbClient.getMovieResponse(tmdbId, LANGUAGE)).thenReturn(tmdbResponse);
		when(mediaMapper.mapToMedia(tmdbResponse)).thenReturn(movie);
		when(mediaRepository.save(movie)).thenReturn(movie);
		when(mediaMapper.mapToMovieDetailsDto(movie)).thenReturn(expectedDto);

		MovieDetailsDto firstRequest = mediaService.getOrFetchMovieById(tmdbId, USERId);
		MovieDetailsDto secondRequest = mediaService.getOrFetchMovieById(tmdbId, USERId);

		assertSame(expectedDto, firstRequest);
		assertSame(expectedDto, secondRequest);
		verify(tmdbClient).getMovieResponse(tmdbId, LANGUAGE);
		verify(mediaMapper).mapToMedia(tmdbResponse);
		verify(mediaRepository).save(movie);
		verify(personService).ensurePeopleExistForCredits(movie.getCredits(), movie.getLanguage());
		verify(mediaMapper, times(2)).mapToMovieDetailsDto(movie);
	}

	@Test
	void returnsCachedTvShowWithoutCallingTmdbOrSavingAgain() {
		Long tmdbId = 2L;
		Media tvShow = createMedia(tmdbId, MediaType.TV, "Test show");
		TvShowDetailsDto expectedDto = createTvShowDetailsDto(tmdbId);

		when(mediaRepository.findByTmdbIdAndMediaTypeAndLanguageId(tmdbId, MediaType.TV, LANGUAGEId))
			.thenReturn(Optional.of(tvShow));
		when(mediaMapper.mapToTvShowDetailsDto(tvShow)).thenReturn(expectedDto);

		TvShowDetailsDto result = mediaService.getOrFetchTvShowById(tmdbId, USERId);

		assertSame(expectedDto, result);
		verify(tmdbClient, never()).getTvShowResponse(tmdbId, LANGUAGE);
		verify(mediaRepository, never()).save(tvShow);
		verify(mediaMapper).mapToTvShowDetailsDto(tvShow);
	}

	@Test
	void fetchesTvShowOnCacheMissAndSavesIt() {
		Long tmdbId = 2L;
		TmdbTvShowResponse tmdbResponse = createTvShowResponse(tmdbId);
		Media tvShow = createMedia(tmdbId, MediaType.TV, "Test show");
		TvShowDetailsDto expectedDto = createTvShowDetailsDto(tmdbId);

		when(mediaRepository.findByTmdbIdAndMediaTypeAndLanguageId(tmdbId, MediaType.TV, LANGUAGEId))
			.thenReturn(Optional.empty());
		when(tmdbClient.getTvShowResponse(tmdbId, LANGUAGE)).thenReturn(tmdbResponse);
		when(mediaMapper.mapToMedia(tmdbResponse)).thenReturn(tvShow);
		when(mediaRepository.save(tvShow)).thenReturn(tvShow);
		when(mediaMapper.mapToTvShowDetailsDto(tvShow)).thenReturn(expectedDto);

		TvShowDetailsDto result = mediaService.getOrFetchTvShowById(tmdbId, USERId);

		assertSame(expectedDto, result);
		verify(tmdbClient).getTvShowResponse(tmdbId, LANGUAGE);
		verify(mediaMapper).mapToMedia(tmdbResponse);
		verify(personService).ensurePeopleExistForCredits(tvShow.getCredits(), tvShow.getLanguage());
		verify(mediaRepository).save(tvShow);
		verify(mediaMapper).mapToTvShowDetailsDto(tvShow);
	}

	@Test
	void usesMediaTypeAsPartOfTheCacheKeyForTheSameTmdbId() {
		Long tmdbId = 1L;
		Media movie = createMedia(tmdbId, MediaType.MOVIE, "Test movie");
		Media tvShow = createMedia(tmdbId, MediaType.TV, "Test show");
		MovieDetailsDto movieDto = createMovieDetailsDto(tmdbId);
		TvShowDetailsDto tvShowDto = createTvShowDetailsDto(tmdbId);

		when(mediaRepository.findByTmdbIdAndMediaTypeAndLanguageId(tmdbId, MediaType.MOVIE, LANGUAGEId))
			.thenReturn(Optional.of(movie));
		when(mediaRepository.findByTmdbIdAndMediaTypeAndLanguageId(tmdbId, MediaType.TV, LANGUAGEId))
			.thenReturn(Optional.of(tvShow));
		when(mediaMapper.mapToMovieDetailsDto(movie)).thenReturn(movieDto);
		when(mediaMapper.mapToTvShowDetailsDto(tvShow)).thenReturn(tvShowDto);

		MovieDetailsDto movieResult = mediaService.getOrFetchMovieById(tmdbId, USERId);
		TvShowDetailsDto tvShowResult = mediaService.getOrFetchTvShowById(tmdbId, USERId);

		assertSame(movieDto, movieResult);
		assertSame(tvShowDto, tvShowResult);
		verify(mediaRepository).findByTmdbIdAndMediaTypeAndLanguageId(tmdbId, MediaType.MOVIE, LANGUAGEId);
		verify(mediaRepository).findByTmdbIdAndMediaTypeAndLanguageId(tmdbId, MediaType.TV, LANGUAGEId);
		verify(tmdbClient, never()).getMovieResponse(tmdbId, LANGUAGE);
		verify(tmdbClient, never()).getTvShowResponse(tmdbId, LANGUAGE);
	}

	@Test
	void propagatesMovieTmdbFailureWithoutMappingOrSavingMedia() {
		Long tmdbId = 1L;
		RuntimeException tmdbFailure = new IllegalStateException("TMDB unavailable");

		when(mediaRepository.findByTmdbIdAndMediaTypeAndLanguageId(tmdbId, MediaType.MOVIE, LANGUAGEId))
			.thenReturn(Optional.empty());
		when(tmdbClient.getMovieResponse(tmdbId, LANGUAGE)).thenThrow(tmdbFailure);

		RuntimeException result = assertThrows(
			RuntimeException.class,
			() -> mediaService.getOrFetchMovieById(tmdbId, USERId)
		);

		assertSame(tmdbFailure, result);
		verify(tmdbClient).getMovieResponse(tmdbId, LANGUAGE);
		verify(mediaMapper, never()).mapToMedia(any(TmdbMovieResponse.class));
		verify(mediaRepository, never()).save(any(Media.class));
		verifyNoInteractions(personService, genreRepository);
	}

	@Test
	void propagatesTvShowTmdbFailureWithoutMappingOrSavingMedia() {
		Long tmdbId = 1L;
		RuntimeException tmdbFailure = new IllegalStateException("TMDB unavailable");

		when(mediaRepository.findByTmdbIdAndMediaTypeAndLanguageId(tmdbId, MediaType.TV, LANGUAGEId))
			.thenReturn(Optional.empty());
		when(tmdbClient.getTvShowResponse(tmdbId, LANGUAGE)).thenThrow(tmdbFailure);

		RuntimeException result = assertThrows(
			RuntimeException.class,
			() -> mediaService.getOrFetchTvShowById(tmdbId, USERId)
		);

		assertSame(tmdbFailure, result);
		verify(tmdbClient).getTvShowResponse(tmdbId, LANGUAGE);
		verify(mediaMapper, never()).mapToMedia(any(TmdbTvShowResponse.class));
		verify(mediaRepository, never()).save(any(Media.class));
		verifyNoInteractions(personService, genreRepository);
	}

	@Test
	void returnsDistinctLocalTitleMatchesAndDoesNotSearchTmdb() {
		String title = "test";
		Media first = createMedia(1L, MediaType.MOVIE, "First");
		Media second = createMedia(2L, MediaType.TV, "Second");
		Media duplicate = createMedia(3L, MediaType.MOVIE, "Duplicate");
		MediaShortInfoDto firstDto = createShortInfoDto(1L, MediaType.MOVIE, "First");
		MediaShortInfoDto secondDto = createShortInfoDto(2L, MediaType.TV, "Second");

		when(mediaRepository.findByTitleContainingIgnoreCaseAndLanguageId(title, LANGUAGEId))
			.thenReturn(List.of(first, second, duplicate));
		when(mediaMapper.mapToShortInfo(first)).thenReturn(firstDto);
		when(mediaMapper.mapToShortInfo(second)).thenReturn(secondDto);
		when(mediaMapper.mapToShortInfo(duplicate)).thenReturn(firstDto);

		Set<MediaShortInfoDto> result = mediaService.findMediaByTitle(title, USERId);

		assertEquals(List.of(firstDto, secondDto), new ArrayList<>(result));
		verify(tmdbClient, never()).getSearchResponse(title, 1, LANGUAGE);
		verify(mediaMapper).mapToShortInfo(first);
		verify(mediaMapper).mapToShortInfo(second);
		verify(mediaMapper).mapToShortInfo(duplicate);
	}

	@Test
	void searchesTmdbWhenThereAreNoLocalTitleMatchesAndFiltersOutPeople() {
		String title = "test";
		TmdbMovieSearchResult movieResult = new TmdbMovieSearchResult(10L, "Movie", null, 8.0);
		TmdbTvSearchResult tvResult = new TmdbTvSearchResult(20L, "Show", null, 7.0);
		TmdbPersonSearchResult personResult = new TmdbPersonSearchResult(30L, "Person", null, null);
		TmdbMultiSearchResponse searchResponse = new TmdbMultiSearchResponse(
			1,
			List.of(movieResult, tvResult, personResult),
			1,
			3
		);
		MediaShortInfoDto movieDto = createShortInfoDto(10L, MediaType.MOVIE, "Movie");
		MediaShortInfoDto tvDto = createShortInfoDto(20L, MediaType.TV, "Show");

		when(mediaRepository.findByTitleContainingIgnoreCaseAndLanguageId(title, LANGUAGEId)).thenReturn(List.of());
		when(tmdbClient.getSearchResponse(title, 1, LANGUAGE)).thenReturn(searchResponse);
		when(mediaMapper.mapToShortInfo(movieResult)).thenReturn(movieDto);
		when(mediaMapper.mapToShortInfo(tvResult)).thenReturn(tvDto);

		Set<MediaShortInfoDto> result = mediaService.findMediaByTitle(title, USERId);

		assertEquals(List.of(movieDto, tvDto), new ArrayList<>(result));
		verify(tmdbClient).getSearchResponse(title, 1, LANGUAGE);
		verify(mediaMapper).mapToShortInfo(movieResult);
		verify(mediaMapper).mapToShortInfo(tvResult);
		verify(mediaMapper, never()).mapToShortInfo(personResult);
	}

	@Test
	void returnsEmptyTitleSearchResultWhenThereAreNoLocalOrTmdbMatches() {
		String title = "missing";
		TmdbMultiSearchResponse searchResponse = new TmdbMultiSearchResponse(1, List.of(), 0, 0);

		when(mediaRepository.findByTitleContainingIgnoreCaseAndLanguageId(title, LANGUAGEId)).thenReturn(List.of());
		when(tmdbClient.getSearchResponse(title, 1, LANGUAGE)).thenReturn(searchResponse);

		Set<MediaShortInfoDto> result = mediaService.findMediaByTitle(title, USERId);

		assertEquals(new LinkedHashSet<>(), result);
		verify(tmdbClient).getSearchResponse(title, 1, LANGUAGE);
	}

	@Test
	void savesMediaAfterEnsuringPeopleAndReplacingTmdbGenresWithExistingAndNewGenres() {
		MediaCredit credit = new MediaCredit();
		List<MediaCredit> credits = List.of(credit);
		Genre tmdbAction = new Genre(28L, "Action");
		Genre tmdbComedy = new Genre(35L, "Comedy");
		Genre existingAction = new Genre(28L, "Stored action");
		Genre newComedy = new Genre(35L, "Comedy");
		Media media = Media.builder()
			              .tmdbId(1L)
			              .mediaType(MediaType.MOVIE)
			              .language(new Language(LANGUAGEId, LANGUAGE))
			              .title("Test media")
			              .genres(new LinkedHashSet<>(List.of(tmdbAction, tmdbComedy)))
			              .credits(credits)
			              .build();

		when(genreRepository.findByTmdbIdAndLanguageId(28L, LANGUAGEId)).thenReturn(Optional.of(existingAction));
		when(genreRepository.findByTmdbIdAndLanguageId(35L, LANGUAGEId)).thenReturn(Optional.empty());
		when(genreRepository.save(tmdbComedy)).thenReturn(newComedy);
		when(mediaRepository.save(media)).thenReturn(media);

		Media result = mediaService.saveMediaWithGenres(media);

		assertSame(media, result);
		assertEquals(Set.of(existingAction, newComedy), media.getGenres());
		InOrder saveOrder = inOrder(personService, mediaRepository);
		saveOrder.verify(personService).ensurePeopleExistForCredits(credits, media.getLanguage());
		saveOrder.verify(mediaRepository).save(media);
		verify(genreRepository).findByTmdbIdAndLanguageId(28L, LANGUAGEId);
		verify(genreRepository).findByTmdbIdAndLanguageId(35L, LANGUAGEId);
		verify(genreRepository).save(tmdbComedy);
	}

	@Test
	void reusesExistingGenreWithoutSavingAnotherRow() {
		Genre genre = new Genre(28L, "Action");
		genre.setLanguage(new Language(LANGUAGEId, LANGUAGE));
		Genre existingGenre = new Genre(28L, "Stored action");
		when(genreRepository.findByTmdbIdAndLanguageId(genre.getTmdbId(), LANGUAGEId))
			.thenReturn(Optional.of(existingGenre));

		Genre result = mediaService.findOrCreateGenre(genre);

		assertSame(existingGenre, result);
		verify(genreRepository, never()).save(genre);
	}

	@Test
	void createsGenreWhenItIsNotStored() {
		Genre genre = new Genre(35L, "Comedy");
		genre.setLanguage(new Language(LANGUAGEId, LANGUAGE));
		when(genreRepository.findByTmdbIdAndLanguageId(genre.getTmdbId(), LANGUAGEId))
			.thenReturn(Optional.empty());
		when(genreRepository.save(genre)).thenReturn(genre);

		Genre result = mediaService.findOrCreateGenre(genre);

		assertSame(genre, result);
		verify(genreRepository).save(genre);
	}

	@Test
	void doesNotSaveMediaWhenEnsuringPeopleFails() {
		MediaCredit credit = new MediaCredit();
		Media media = Media.builder()
			              .tmdbId(1L)
			              .mediaType(MediaType.MOVIE)
			              .language(new Language(LANGUAGEId, LANGUAGE))
			              .title("Test media")
			              .genres(Set.of(new Genre(28L, "Action")))
			              .credits(List.of(credit))
			              .build();
		RuntimeException personFailure = new IllegalStateException("Could not save people");

		doThrow(personFailure)
			.when(personService)
			.ensurePeopleExistForCredits(media.getCredits(), media.getLanguage());

		RuntimeException result = assertThrows(
			RuntimeException.class,
			() -> mediaService.saveMediaWithGenres(media)
		);

		assertSame(personFailure, result);
		verify(personService).ensurePeopleExistForCredits(media.getCredits(), media.getLanguage());
		verifyNoInteractions(genreRepository);
		verify(mediaRepository, never()).save(any(Media.class));
	}

	@Test
	void doesNotSaveMediaWhenGenreLookupFails() {
		Genre genre = new Genre(28L, "Action");
		Media media = Media.builder()
			              .tmdbId(1L)
			              .mediaType(MediaType.MOVIE)
			              .language(new Language(LANGUAGEId, LANGUAGE))
			              .title("Test media")
			              .genres(Set.of(genre))
			              .credits(List.of())
			              .build();
		RuntimeException genreFailure = new IllegalStateException("Could not load genre");

		when(genreRepository.findByTmdbIdAndLanguageId(genre.getTmdbId(), LANGUAGEId)).thenThrow(genreFailure);

		RuntimeException result = assertThrows(
			RuntimeException.class,
			() -> mediaService.saveMediaWithGenres(media)
		);

		assertSame(genreFailure, result);
		verify(personService).ensurePeopleExistForCredits(media.getCredits(), media.getLanguage());
		verify(genreRepository).findByTmdbIdAndLanguageId(genre.getTmdbId(), LANGUAGEId);
		verify(mediaRepository, never()).save(any(Media.class));
	}

	@Test
	void refetchesMediaWhenTheUsersLanguageChanges() {
		Long tmdbId = 1L;
		String newLanguage = "ru-RU";
		Long newLanguageId = 2L;
		Media englishMovie = createMedia(tmdbId, MediaType.MOVIE, "English title");
		Media russianMovie = createMedia(tmdbId, MediaType.MOVIE, "Русское название");
		russianMovie.setLanguage(new Language(newLanguageId, newLanguage));
		TmdbMovieResponse response = createMovieResponse(tmdbId);
		MovieDetailsDto englishDto = createMovieDetailsDto(tmdbId);
		MovieDetailsDto russianDto = createMovieDetailsDto(tmdbId);

		when(userSettingsService.getUserLanguage(USERId))
			.thenReturn(new Language(LANGUAGEId, LANGUAGE), new Language(newLanguageId, newLanguage));
		when(mediaRepository.findByTmdbIdAndMediaTypeAndLanguageId(tmdbId, MediaType.MOVIE, LANGUAGEId))
			.thenReturn(Optional.of(englishMovie));
		when(mediaRepository.findByTmdbIdAndMediaTypeAndLanguageId(tmdbId, MediaType.MOVIE, newLanguageId))
			.thenReturn(Optional.empty())
			.thenReturn(Optional.of(russianMovie));
		when(tmdbClient.getMovieResponse(tmdbId, newLanguage)).thenReturn(response);
		when(mediaMapper.mapToMedia(response)).thenReturn(russianMovie);
		when(mediaRepository.save(russianMovie)).thenReturn(russianMovie);
		when(mediaMapper.mapToMovieDetailsDto(englishMovie)).thenReturn(englishDto);
		when(mediaMapper.mapToMovieDetailsDto(russianMovie)).thenReturn(russianDto);

		MovieDetailsDto firstResult = mediaService.getOrFetchMovieById(tmdbId, USERId);
		MovieDetailsDto secondResult = mediaService.getOrFetchMovieById(tmdbId, USERId);
		MovieDetailsDto thirdResult = mediaService.getOrFetchMovieById(tmdbId, USERId);

		assertSame(englishDto, firstResult);
		assertSame(russianDto, secondResult);
		assertSame(russianDto, thirdResult);
		assertEquals(newLanguage, russianMovie.getLanguage().getCode());
		verify(tmdbClient).getMovieResponse(tmdbId, newLanguage);
		verify(mediaRepository).save(russianMovie);
	}

	@Test
	void rejectsMediaRequestWhenUserLanguageSettingsAreMissing() {
		Long userId = 999L;
		when(userSettingsService.getUserLanguage(userId)).thenThrow(new IllegalArgumentException("Language settings not found"));

		assertThrows(
			IllegalArgumentException.class,
			() -> mediaService.getOrFetchMovieById(1L, userId)
		);

		verifyNoInteractions(mediaRepository, tmdbClient);
	}

	private Media createMedia(Long tmdbId, MediaType mediaType, String title) {
		return Media.builder()
			       .tmdbId(tmdbId)
			       .mediaType(mediaType)
			       .language(new Language(LANGUAGEId, LANGUAGE))
			       .detailsFetchedAt(LocalDateTime.now())
			       .title(title)
			       .genres(Set.of())
			       .credits(List.of())
			       .build();
	}

	private MovieDetailsDto createMovieDetailsDto(Long tmdbId) {
		return new MovieDetailsDto(
			tmdbId,
			"Test movie",
			null,
			null,
			null,
			null,
			null,
			null,
			Set.of(),
			List.of(),
			List.of(),
			List.of(),
			List.of()
		);
	}

	private TvShowDetailsDto createTvShowDetailsDto(Long tmdbId) {
		return new TvShowDetailsDto(
			tmdbId,
			"Test show",
			null,
			null,
			null,
			null,
			null,
			null,
			null,
			Set.of(),
			List.of(),
			List.of(),
			List.of(),
			List.of()
		);
	}

	private MediaShortInfoDto createShortInfoDto(Long tmdbId, MediaType mediaType, String title) {
		return new MediaShortInfoDto(tmdbId, mediaType, title, null, null);
	}

	private TmdbMovieResponse createMovieResponse(Long tmdbId) {
		return new TmdbMovieResponse(
			tmdbId,
			"Test movie",
			null,
			null,
			null,
			null,
			null,
			null,
			List.of(),
			null,
			null,
			null
		);
	}

	private TmdbTvShowResponse createTvShowResponse(Long tmdbId) {
		return new TmdbTvShowResponse(
			tmdbId,
			"Test show",
			null,
			null,
			null,
			null,
			null,
			null,
			null,
			null,
			List.of(),
			null,
			null,
			null
		);
	}
}