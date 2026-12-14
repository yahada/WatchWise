package com.yahada.service;

import com.yahada.dto.media.MediaShortInfoDto;
import com.yahada.dto.media.MovieDetailsDto;
import com.yahada.dto.media.TvShowDetailsDto;
import com.yahada.entity.enums.MediaType;
import com.yahada.entity.media.Genre;
import com.yahada.entity.media.Media;
import com.yahada.entity.media.MediaCredit;
import com.yahada.integration.tmdb.TmdbClient;
import com.yahada.integration.tmdb.dto.responses.TmdbMovieResponse;
import com.yahada.integration.tmdb.dto.responses.TmdbMultiSearchResponse;
import com.yahada.integration.tmdb.dto.responses.TmdbTvShowResponse;
import com.yahada.integration.tmdb.dto.search.TmdbMovieSearchResult;
import com.yahada.integration.tmdb.dto.search.TmdbPersonSearchResult;
import com.yahada.integration.tmdb.dto.search.TmdbTvSearchResult;
import com.yahada.mapper.MediaMapper;
import com.yahada.repository.GenreRepository;
import com.yahada.repository.MediaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
	private MediaRepository mediaRepository;
	private GenreRepository genreRepository;
	private PersonService personService;
	private TmdbClient tmdbClient;
	private MediaMapper mediaMapper;
	private MediaService mediaService;

	@BeforeEach
	void setUp() {
		mediaRepository = mock(MediaRepository.class);
		genreRepository = mock(GenreRepository.class);
		personService = mock(PersonService.class);
		tmdbClient = mock(TmdbClient.class);
		mediaMapper = mock(MediaMapper.class);

		mediaService = new MediaService(
			mediaRepository,
			genreRepository,
			personService,
			tmdbClient,
			mediaMapper
		);
	}

	@Test
	void returnsCachedMovieWithoutCallingTmdbOrSavingAgain() {
		Long tmdbId = 1L;
		Media movie = createMedia(tmdbId, MediaType.MOVIE, "Test movie");
		MovieDetailsDto expectedDto = createMovieDetailsDto(tmdbId);

		when(mediaRepository.findByTmdbIdAndMediaType(tmdbId, MediaType.MOVIE))
			.thenReturn(Optional.of(movie));
		when(mediaMapper.mapToMovieDetailsDto(movie)).thenReturn(expectedDto);

		MovieDetailsDto result = mediaService.getOrFetchMovieById(tmdbId);

		assertSame(expectedDto, result);
		verify(tmdbClient, never()).getMovieResponse(tmdbId);
		verify(mediaRepository, never()).save(movie);
		verify(mediaMapper).mapToMovieDetailsDto(movie);
	}

	@Test
	void fetchesMovieOnlyOnceAndReturnsItFromCacheOnTheNextRequest() {
		Long tmdbId = 1L;
		TmdbMovieResponse tmdbResponse = createMovieResponse(tmdbId);
		Media movie = createMedia(tmdbId, MediaType.MOVIE, "Test movie");
		MovieDetailsDto expectedDto = createMovieDetailsDto(tmdbId);

		when(mediaRepository.findByTmdbIdAndMediaType(tmdbId, MediaType.MOVIE))
			.thenReturn(Optional.empty())
			.thenReturn(Optional.of(movie));
		when(tmdbClient.getMovieResponse(tmdbId)).thenReturn(tmdbResponse);
		when(mediaMapper.mapToMedia(tmdbResponse)).thenReturn(movie);
		when(mediaRepository.save(movie)).thenReturn(movie);
		when(mediaMapper.mapToMovieDetailsDto(movie)).thenReturn(expectedDto);

		MovieDetailsDto firstRequest = mediaService.getOrFetchMovieById(tmdbId);
		MovieDetailsDto secondRequest = mediaService.getOrFetchMovieById(tmdbId);

		assertSame(expectedDto, firstRequest);
		assertSame(expectedDto, secondRequest);
		verify(tmdbClient).getMovieResponse(tmdbId);
		verify(mediaMapper).mapToMedia(tmdbResponse);
		verify(mediaRepository).save(movie);
		verify(personService).ensurePeopleExistForCredits(movie.getCredits());
		verify(mediaMapper, times(2)).mapToMovieDetailsDto(movie);
	}

	@Test
	void returnsCachedTvShowWithoutCallingTmdbOrSavingAgain() {
		Long tmdbId = 2L;
		Media tvShow = createMedia(tmdbId, MediaType.TV, "Test show");
		TvShowDetailsDto expectedDto = createTvShowDetailsDto(tmdbId);

		when(mediaRepository.findByTmdbIdAndMediaType(tmdbId, MediaType.TV))
			.thenReturn(Optional.of(tvShow));
		when(mediaMapper.mapToTvShowDetailsDto(tvShow)).thenReturn(expectedDto);

		TvShowDetailsDto result = mediaService.getOrFetchTvShowById(tmdbId);

		assertSame(expectedDto, result);
		verify(tmdbClient, never()).getTvShowResponse(tmdbId);
		verify(mediaRepository, never()).save(tvShow);
		verify(mediaMapper).mapToTvShowDetailsDto(tvShow);
	}

	@Test
	void fetchesTvShowOnCacheMissAndSavesIt() {
		Long tmdbId = 2L;
		TmdbTvShowResponse tmdbResponse = createTvShowResponse(tmdbId);
		Media tvShow = createMedia(tmdbId, MediaType.TV, "Test show");
		TvShowDetailsDto expectedDto = createTvShowDetailsDto(tmdbId);

		when(mediaRepository.findByTmdbIdAndMediaType(tmdbId, MediaType.TV))
			.thenReturn(Optional.empty());
		when(tmdbClient.getTvShowResponse(tmdbId)).thenReturn(tmdbResponse);
		when(mediaMapper.mapToMedia(tmdbResponse)).thenReturn(tvShow);
		when(mediaRepository.save(tvShow)).thenReturn(tvShow);
		when(mediaMapper.mapToTvShowDetailsDto(tvShow)).thenReturn(expectedDto);

		TvShowDetailsDto result = mediaService.getOrFetchTvShowById(tmdbId);

		assertSame(expectedDto, result);
		verify(tmdbClient).getTvShowResponse(tmdbId);
		verify(mediaMapper).mapToMedia(tmdbResponse);
		verify(personService).ensurePeopleExistForCredits(tvShow.getCredits());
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

		when(mediaRepository.findByTmdbIdAndMediaType(tmdbId, MediaType.MOVIE))
			.thenReturn(Optional.of(movie));
		when(mediaRepository.findByTmdbIdAndMediaType(tmdbId, MediaType.TV))
			.thenReturn(Optional.of(tvShow));
		when(mediaMapper.mapToMovieDetailsDto(movie)).thenReturn(movieDto);
		when(mediaMapper.mapToTvShowDetailsDto(tvShow)).thenReturn(tvShowDto);

		MovieDetailsDto movieResult = mediaService.getOrFetchMovieById(tmdbId);
		TvShowDetailsDto tvShowResult = mediaService.getOrFetchTvShowById(tmdbId);

		assertSame(movieDto, movieResult);
		assertSame(tvShowDto, tvShowResult);
		verify(mediaRepository).findByTmdbIdAndMediaType(tmdbId, MediaType.MOVIE);
		verify(mediaRepository).findByTmdbIdAndMediaType(tmdbId, MediaType.TV);
		verify(tmdbClient, never()).getMovieResponse(tmdbId);
		verify(tmdbClient, never()).getTvShowResponse(tmdbId);
	}

	@Test
	void propagatesMovieTmdbFailureWithoutMappingOrSavingMedia() {
		Long tmdbId = 1L;
		RuntimeException tmdbFailure = new IllegalStateException("TMDB unavailable");

		when(mediaRepository.findByTmdbIdAndMediaType(tmdbId, MediaType.MOVIE))
			.thenReturn(Optional.empty());
		when(tmdbClient.getMovieResponse(tmdbId)).thenThrow(tmdbFailure);

		RuntimeException result = assertThrows(
			RuntimeException.class,
			() -> mediaService.getOrFetchMovieById(tmdbId)
		);

		assertSame(tmdbFailure, result);
		verify(tmdbClient).getMovieResponse(tmdbId);
		verify(mediaMapper, never()).mapToMedia(any(TmdbMovieResponse.class));
		verify(mediaRepository, never()).save(any(Media.class));
		verifyNoInteractions(personService, genreRepository);
	}

	@Test
	void propagatesTvShowTmdbFailureWithoutMappingOrSavingMedia() {
		Long tmdbId = 1L;
		RuntimeException tmdbFailure = new IllegalStateException("TMDB unavailable");

		when(mediaRepository.findByTmdbIdAndMediaType(tmdbId, MediaType.TV))
			.thenReturn(Optional.empty());
		when(tmdbClient.getTvShowResponse(tmdbId)).thenThrow(tmdbFailure);

		RuntimeException result = assertThrows(
			RuntimeException.class,
			() -> mediaService.getOrFetchTvShowById(tmdbId)
		);

		assertSame(tmdbFailure, result);
		verify(tmdbClient).getTvShowResponse(tmdbId);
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

		when(mediaRepository.findByTitleContainingIgnoreCase(title))
			.thenReturn(List.of(first, second, duplicate));
		when(mediaMapper.mapToShortInfo(first)).thenReturn(firstDto);
		when(mediaMapper.mapToShortInfo(second)).thenReturn(secondDto);
		when(mediaMapper.mapToShortInfo(duplicate)).thenReturn(firstDto);

		Set<MediaShortInfoDto> result = mediaService.findMediaByTitle(title);

		assertEquals(List.of(firstDto, secondDto), new ArrayList<>(result));
		verify(tmdbClient, never()).getSearchResponse(title, 1);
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

		when(mediaRepository.findByTitleContainingIgnoreCase(title)).thenReturn(List.of());
		when(tmdbClient.getSearchResponse(title, 1)).thenReturn(searchResponse);
		when(mediaMapper.mapToShortInfo(movieResult)).thenReturn(movieDto);
		when(mediaMapper.mapToShortInfo(tvResult)).thenReturn(tvDto);

		Set<MediaShortInfoDto> result = mediaService.findMediaByTitle(title);

		assertEquals(List.of(movieDto, tvDto), new ArrayList<>(result));
		verify(tmdbClient).getSearchResponse(title, 1);
		verify(mediaMapper).mapToShortInfo(movieResult);
		verify(mediaMapper).mapToShortInfo(tvResult);
		verify(mediaMapper, never()).mapToShortInfo(personResult);
	}

	@Test
	void returnsEmptyTitleSearchResultWhenThereAreNoLocalOrTmdbMatches() {
		String title = "missing";
		TmdbMultiSearchResponse searchResponse = new TmdbMultiSearchResponse(1, List.of(), 0, 0);

		when(mediaRepository.findByTitleContainingIgnoreCase(title)).thenReturn(List.of());
		when(tmdbClient.getSearchResponse(title, 1)).thenReturn(searchResponse);

		Set<MediaShortInfoDto> result = mediaService.findMediaByTitle(title);

		assertEquals(new LinkedHashSet<>(), result);
		verify(tmdbClient).getSearchResponse(title, 1);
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
			              .title("Test media")
			              .genres(new LinkedHashSet<>(List.of(tmdbAction, tmdbComedy)))
			              .credits(credits)
			              .build();

		when(genreRepository.findByTmdbId(28L)).thenReturn(Optional.of(existingAction));
		when(genreRepository.findByTmdbId(35L)).thenReturn(Optional.empty());
		when(genreRepository.save(tmdbComedy)).thenReturn(newComedy);
		when(mediaRepository.save(media)).thenReturn(media);

		Media result = mediaService.saveMediaWithGenres(media);

		assertSame(media, result);
		assertEquals(Set.of(existingAction, newComedy), media.getGenres());
		InOrder saveOrder = inOrder(personService, mediaRepository);
		saveOrder.verify(personService).ensurePeopleExistForCredits(credits);
		saveOrder.verify(mediaRepository).save(media);
		verify(genreRepository).findByTmdbId(28L);
		verify(genreRepository).findByTmdbId(35L);
		verify(genreRepository).save(tmdbComedy);
	}

	@Test
	void reusesExistingGenreWithoutSavingAnotherRow() {
		Genre genre = new Genre(28L, "Action");
		Genre existingGenre = new Genre(28L, "Stored action");
		when(genreRepository.findByTmdbId(genre.getTmdbId())).thenReturn(Optional.of(existingGenre));

		Genre result = mediaService.findOrCreateGenre(genre);

		assertSame(existingGenre, result);
		verify(genreRepository, never()).save(genre);
	}

	@Test
	void createsGenreWhenItIsNotStored() {
		Genre genre = new Genre(35L, "Comedy");
		when(genreRepository.findByTmdbId(genre.getTmdbId())).thenReturn(Optional.empty());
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
			              .title("Test media")
			              .genres(Set.of(new Genre(28L, "Action")))
			              .credits(List.of(credit))
			              .build();
		RuntimeException personFailure = new IllegalStateException("Could not save people");

		doThrow(personFailure)
			.when(personService)
			.ensurePeopleExistForCredits(media.getCredits());

		RuntimeException result = assertThrows(
			RuntimeException.class,
			() -> mediaService.saveMediaWithGenres(media)
		);

		assertSame(personFailure, result);
		verify(personService).ensurePeopleExistForCredits(media.getCredits());
		verifyNoInteractions(genreRepository);
		verify(mediaRepository, never()).save(any(Media.class));
	}

	@Test
	void doesNotSaveMediaWhenGenreLookupFails() {
		Genre genre = new Genre(28L, "Action");
		Media media = Media.builder()
			              .tmdbId(1L)
			              .mediaType(MediaType.MOVIE)
			              .title("Test media")
			              .genres(Set.of(genre))
			              .credits(List.of())
			              .build();
		RuntimeException genreFailure = new IllegalStateException("Could not load genre");

		when(genreRepository.findByTmdbId(genre.getTmdbId())).thenThrow(genreFailure);

		RuntimeException result = assertThrows(
			RuntimeException.class,
			() -> mediaService.saveMediaWithGenres(media)
		);

		assertSame(genreFailure, result);
		verify(personService).ensurePeopleExistForCredits(media.getCredits());
		verify(genreRepository).findByTmdbId(genre.getTmdbId());
		verify(mediaRepository, never()).save(any(Media.class));
	}

	private Media createMedia(Long tmdbId, MediaType mediaType, String title) {
		return Media.builder()
			       .tmdbId(tmdbId)
			       .mediaType(mediaType)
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