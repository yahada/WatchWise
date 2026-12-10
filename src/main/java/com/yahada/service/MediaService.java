package com.yahada.service;


import com.yahada.dto.MediaShortInfo;
import com.yahada.dto.MovieDetailsDto;
import com.yahada.dto.TvShowDetailsDto;
import com.yahada.entity.Media;
import com.yahada.entity.MediaType;
import com.yahada.mapper.MediaMapper;
import com.yahada.net.client.WatchWiseClient;
import com.yahada.net.tmdb.dto.responses.TmdbMovieResponse;
import com.yahada.net.tmdb.dto.responses.TmdbTvShowResponse;
import com.yahada.net.tmdb.dto.search.SearchResult;
import com.yahada.net.tmdb.dto.search.TmdbMovieSearchResult;
import com.yahada.net.tmdb.dto.search.TmdbTvSearchResult;
import com.yahada.repoitory.MediaRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;

@Service
public class MediaService {
	private final MediaRepository mediaRepository;
	private final WatchWiseClient watchWiseClient;
	private final MediaMapper mediaMapper;

	public MediaService(MediaRepository mediaRepository, WatchWiseClient watchWiseClient, MediaMapper mediaMapper) {
		this.mediaRepository = mediaRepository;
		this.watchWiseClient = watchWiseClient;
		this.mediaMapper = mediaMapper;
	}

	public MovieDetailsDto getOrFetchMovieById(Long tmdbId) {
		Media media = getOrFetchMedia(tmdbId, MediaType.MOVIE);
		return mediaMapper.mapToMovieDetailsDto(media);
	}

	public TvShowDetailsDto getOrFetchTvShowById(Long tmdbId) {
		Media media = getOrFetchMedia(tmdbId, MediaType.TV);
		return mediaMapper.mapToTvShowDetailsDto(media);
	}

	public Set<MediaShortInfo> findMediaByTitle(String title) {
		List<MediaShortInfo> localMedia = findMediaByTitleLocally(title);
		List<MediaShortInfo> wideMedia = findMediaByTitleWidely(title);

		Set<MediaShortInfo> mediaSet = new LinkedHashSet<>(localMedia);
		mediaSet.addAll(wideMedia);
		return mediaSet;
	}

	private List<MediaShortInfo> findMediaByTitleLocally(String title) {
		return mediaRepository.findByTitleContainingIgnoreCase(title)
			       .stream()
			       .map(mediaMapper::mapToShortInfo)
			       .toList();
	}

	private List<MediaShortInfo> findMediaByTitleWidely(String title) {
		return watchWiseClient.getSearchResponse(title, 1)
			       .results()
			       .stream()
			       .filter(result -> result instanceof TmdbMovieSearchResult
				                         || result instanceof TmdbTvSearchResult)
			       .map(mediaMapper::mapToShortInfo)
			       .toList();
	}


	private Media fetchMovieFromTmdb(Long tmdbId) {
		Media movie = mediaMapper.mapToMedia(watchWiseClient.getMovieResponse(tmdbId));
		return mediaRepository.save(movie);
	}

	private Media fetchTvShowFromTmdb(Long tmdbId) {
		Media tvShow = mediaMapper.mapToMedia(watchWiseClient.getTvShowResponse(tmdbId));
		return mediaRepository.save(tvShow);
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
