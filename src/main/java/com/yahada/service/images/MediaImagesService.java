package com.yahada.service.images;

import com.yahada.dto.images.MediaImageListDto;
import com.yahada.entity.enums.MediaType;
import com.yahada.entity.images.MediaImage;
import com.yahada.entity.user.Language;
import com.yahada.integration.tmdb.TmdbClient;
import com.yahada.integration.tmdb.dto.images.TmdbMovieImagesResponse;
import com.yahada.integration.tmdb.dto.images.TmdbTvShowImagesResponse;
import com.yahada.mapper.images.MediaImagesMapper;
import com.yahada.repository.images.MediaImagesRepository;
import com.yahada.service.user.UserSettingsService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
class MediaImagesService {
	private final MediaImagesRepository mediaImagesRepository;
	private final MediaImagesMapper mediaImagesMapper;
	private final TmdbClient tmdbClient;
	private final UserSettingsService userSettingsService;

	public MediaImagesService(MediaImagesRepository mediaImagesRepository,
	                          MediaImagesMapper mediaImagesMapper,
	                          TmdbClient tmdbClient,
	                          UserSettingsService userSettingsService) {
		this.mediaImagesRepository = mediaImagesRepository;
		this.mediaImagesMapper = mediaImagesMapper;
		this.tmdbClient = tmdbClient;
		this.userSettingsService = userSettingsService;
	}

	MediaImageListDto getOrFetchMovieImages(Long tmdbId, Long userId) {
		Language language = userSettingsService.getUserLanguage(userId);
		List<MediaImage> mediaImages =
			mediaImagesRepository.getMediaImagesByTmdbIdAndMediaTypeAndLanguageId(tmdbId, MediaType.MOVIE, language.getId());
		if (mediaImages.isEmpty()) {
			mediaImages = fetchAndSaveMovieImages(tmdbId, language);
		}
		return mediaImagesMapper.mapToMediaImageList(mediaImages, tmdbId, MediaType.MOVIE);
	}

	MediaImageListDto getOrFetchTvShowImages(Long tmdbId, Long userId) {
		Language language = userSettingsService.getUserLanguage(userId);
		List<MediaImage> mediaImages =
			mediaImagesRepository.getMediaImagesByTmdbIdAndMediaTypeAndLanguageId(tmdbId, MediaType.TV, language.getId());
		if (mediaImages.isEmpty()) {
			mediaImages = fetchAndSaveTvShowImages(tmdbId, language);
		}
		return mediaImagesMapper.mapToMediaImageList(mediaImages, tmdbId, MediaType.TV);
	}


	private List<MediaImage> fetchAndSaveMovieImages(Long tmdbId, Language language) {
		TmdbMovieImagesResponse response = tmdbClient.getMovieImagesResponse(tmdbId, language.getCode());
		List<MediaImage> mediaImages = mediaImagesMapper.mapTmdbMovieImagesResponse(response, language);
		return mediaImagesRepository.saveAll(mediaImages);
	}

	private List<MediaImage> fetchAndSaveTvShowImages(Long tmdbId, Language language) {
		TmdbTvShowImagesResponse response = tmdbClient.getTvShowImagesResponse(tmdbId, language.getCode());
		List<MediaImage> mediaImages = mediaImagesMapper.mapTmdbTvShowImagesResponse(response, language);
		return mediaImagesRepository.saveAll(mediaImages);
	}

}
