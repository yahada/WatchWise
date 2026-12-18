package com.yahada.service;

import com.yahada.dto.media.MediaShortInfoDto;
import com.yahada.dto.media.MovieDetailsDto;
import com.yahada.dto.media.TvShowDetailsDto;
import com.yahada.entity.media.Genre;
import com.yahada.entity.media.Media;
import com.yahada.entity.enums.MediaType;
import com.yahada.entity.user.Language;
import com.yahada.entity.user.UserSettings;
import com.yahada.mapper.MediaMapper;
import com.yahada.integration.tmdb.TmdbClient;
import com.yahada.integration.tmdb.dto.search.TmdbMovieSearchResult;
import com.yahada.integration.tmdb.dto.search.TmdbTvSearchResult;
import com.yahada.repository.GenreRepository;
import com.yahada.repository.MediaRepository;
import com.yahada.repository.UserSettingsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class MediaService {
	private final MediaRepository mediaRepository;
	private final GenreRepository genreRepository;
	private final UserSettingsRepository userSettingsRepository;
	private final PersonService personService;
	private final TmdbClient tmdbClient;
	private final MediaMapper mediaMapper;

	public MediaService(
		MediaRepository mediaRepository,
		GenreRepository genreRepository,
		UserSettingsRepository userSettingsRepository,
		PersonService personService,
		TmdbClient tmdbClient,
		MediaMapper mediaMapper
	) {
		this.mediaRepository = mediaRepository;
		this.genreRepository = genreRepository;
		this.userSettingsRepository = userSettingsRepository;
		this.personService = personService;
		this.tmdbClient = tmdbClient;
		this.mediaMapper = mediaMapper;
	}

	@Transactional
	public MovieDetailsDto getOrFetchMovieById(Long tmdbId, Long userId) {
		Language language = getUserLanguage(userId);
		Media media = getOrFetchMedia(tmdbId, MediaType.MOVIE, language);
		return mediaMapper.mapToMovieDetailsDto(media);
	}

	@Transactional
	public TvShowDetailsDto getOrFetchTvShowById(Long tmdbId, Long userId) {
		Language language = getUserLanguage(userId);
		Media media = getOrFetchMedia(tmdbId, MediaType.TV, language);
		return mediaMapper.mapToTvShowDetailsDto(media);
	}

	@Transactional
	public Set<MediaShortInfoDto> findMediaByTitle(String title, Long userId) {
		Language language = getUserLanguage(userId);
		List<MediaShortInfoDto> localMedia = findMediaByTitleLocally(title, language);
		if (!localMedia.isEmpty()) {
			return new LinkedHashSet<>(localMedia);
		}
		return new LinkedHashSet<>(findMediaByTitleWidely(title, language));
	}

	private List<MediaShortInfoDto> findMediaByTitleLocally(String title, Language language) {
		return mediaRepository
			       .findByTitleContainingIgnoreCaseAndLanguageId(title, language.getId())
			       .stream()
			       .map(mediaMapper::mapToShortInfo)
			       .toList();
	}

	private List<MediaShortInfoDto> findMediaByTitleWidely(String title, Language language) {
		return tmdbClient
			       .getSearchResponse(title, 1, language.getCode())
			       .results()
			       .stream()
			       .filter(result -> result instanceof TmdbMovieSearchResult
				                         || result instanceof TmdbTvSearchResult)
			       .map(mediaMapper::mapToShortInfo)
			       .toList();
	}

	private Media fetchMovieFromTmdb(Long tmdbId, Language language) {
		Media movie = mediaMapper.mapToMedia(tmdbClient.getMovieResponse(tmdbId, language.getCode()));
		movie.setLanguage(language);
		return saveMediaWithGenres(movie);
	}

	private Media fetchTvShowFromTmdb(Long tmdbId, Language language) {
		Media tvShow = mediaMapper.mapToMedia(tmdbClient.getTvShowResponse(tmdbId, language.getCode()));
		tvShow.setLanguage(language);
		return saveMediaWithGenres(tvShow);
	}

	public Media saveMediaWithGenres(Media media) {
		personService.ensurePeopleExistForCredits(media.getCredits(), media.getLanguage());
		Set<Genre> genres = media
			                    .getGenres()
			                    .stream()
			                    .map(genre -> {
					                    genre.setLanguage(media.getLanguage());
				                    return findOrCreateGenre(genre);
			                    })
			                    .collect(Collectors.toSet());

		media.setGenres(genres);
		return mediaRepository.save(media);
	}

	public Genre findOrCreateGenre(Genre genre) {
		return genreRepository
			       .findByTmdbIdAndLanguageId(genre.getTmdbId(), genre.getLanguage().getId())
			       .orElseGet(() -> genreRepository.save(genre));
	}

	private Media getOrFetchMedia(Long tmdbId, MediaType mediaType, Language language) {
		return mediaRepository
			       .findByTmdbIdAndMediaTypeAndLanguageId(tmdbId, mediaType, language.getId())
			       .orElseGet(() -> switch (mediaType) {
				       case MOVIE -> fetchMovieFromTmdb(tmdbId, language);
				       case TV -> fetchTvShowFromTmdb(tmdbId, language);
			       });
	}

	private Language getUserLanguage(Long userId) {
		return userSettingsRepository
			       .findById(userId)
			       .map(UserSettings::getLanguage)
			       .filter(language -> language.getCode() != null && !language.getCode().isBlank())
			       .orElseThrow(() -> new IllegalArgumentException(
				       "Language settings not found for user " + userId
			       ));
	}
}
