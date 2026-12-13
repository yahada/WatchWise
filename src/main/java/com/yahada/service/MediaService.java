package com.yahada.service;

import com.yahada.dto.media.MediaShortInfoDto;
import com.yahada.dto.media.MovieDetailsDto;
import com.yahada.dto.media.TvShowDetailsDto;
import com.yahada.entity.media.Genre;
import com.yahada.entity.media.Media;
import com.yahada.entity.enums.MediaType;
import com.yahada.mapper.MediaMapper;
import com.yahada.integration.tmdb.TmdbClient;
import com.yahada.integration.tmdb.dto.search.TmdbMovieSearchResult;
import com.yahada.integration.tmdb.dto.search.TmdbTvSearchResult;
import com.yahada.repository.GenreRepository;
import com.yahada.repository.MediaRepository;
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
	private final PersonService personService;
	private final TmdbClient tmdbClient;
	private final MediaMapper mediaMapper;

	public MediaService(
		MediaRepository mediaRepository,
		GenreRepository genreRepository,
		PersonService personService,
		TmdbClient tmdbClient,
		MediaMapper mediaMapper
	) {
		this.mediaRepository = mediaRepository;
		this.genreRepository = genreRepository;
		this.personService = personService;
		this.tmdbClient = tmdbClient;
		this.mediaMapper = mediaMapper;
	}

	@Transactional
	public MovieDetailsDto getOrFetchMovieById(Long tmdbId) {
		Media media = getOrFetchMedia(tmdbId, MediaType.MOVIE);
		return mediaMapper.mapToMovieDetailsDto(media);
	}

	@Transactional
	public TvShowDetailsDto getOrFetchTvShowById(Long tmdbId) {
		Media media = getOrFetchMedia(tmdbId, MediaType.TV);
		return mediaMapper.mapToTvShowDetailsDto(media);
	}

	public Set<MediaShortInfoDto> findMediaByTitle(String title) {
		List<MediaShortInfoDto> localMedia = findMediaByTitleLocally(title);
		if (!localMedia.isEmpty()) {
			return new LinkedHashSet<>(localMedia);
		}
		return new LinkedHashSet<>(findMediaByTitleWidely(title));
	}

	private List<MediaShortInfoDto> findMediaByTitleLocally(String title) {
		return mediaRepository
			       .findByTitleContainingIgnoreCase(title)
			       .stream()
			       .map(mediaMapper::mapToShortInfo)
			       .toList();
	}

	private List<MediaShortInfoDto> findMediaByTitleWidely(String title) {
		return tmdbClient
			       .getSearchResponse(title, 1)
			       .results()
			       .stream()
			       .filter(result -> result instanceof TmdbMovieSearchResult
				                         || result instanceof TmdbTvSearchResult)
			       .map(mediaMapper::mapToShortInfo)
			       .toList();
	}

	private Media fetchMovieFromTmdb(Long tmdbId) {
		Media movie = mediaMapper.mapToMedia(tmdbClient.getMovieResponse(tmdbId));
		return saveMediaWithGenres(movie);
	}

	private Media fetchTvShowFromTmdb(Long tmdbId) {
		Media tvShow = mediaMapper.mapToMedia(tmdbClient.getTvShowResponse(tmdbId));
		return saveMediaWithGenres(tvShow);
	}

	private Media saveMediaWithGenres(Media media) {
		personService.ensurePeopleExistForCredits(media.getCredits());
		Set<Genre> genres = media
			                    .getGenres()
			                    .stream()
			                    .map(this::findOrCreateGenre)
			                    .collect(Collectors.toSet());

		media.setGenres(genres);
		return mediaRepository.save(media);
	}

	private Genre findOrCreateGenre(Genre genre) {
		return genreRepository
			       .findByTmdbId(genre.getTmdbId())
			       .orElseGet(() -> genreRepository.save(genre));
	}

	private Media getOrFetchMedia(Long tmdbId, MediaType mediaType) {
		return mediaRepository
			       .findByTmdbIdAndMediaType(tmdbId, mediaType)
			       .orElseGet(() -> switch (mediaType) {
				       case MOVIE -> fetchMovieFromTmdb(tmdbId);
				       case TV -> fetchTvShowFromTmdb(tmdbId);
			       });
	}
}
