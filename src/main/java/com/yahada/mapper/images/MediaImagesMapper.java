package com.yahada.mapper.images;

import com.yahada.dto.images.ImageDto;
import com.yahada.dto.images.MediaImageListDto;
import com.yahada.entity.enums.MediaImageType;
import com.yahada.entity.enums.MediaType;
import com.yahada.entity.images.MediaImage;
import com.yahada.entity.user.Language;
import com.yahada.integration.tmdb.dto.images.TmdbImage;
import com.yahada.integration.tmdb.dto.images.TmdbMovieImagesResponse;
import com.yahada.integration.tmdb.dto.images.TmdbTvShowImagesResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class MediaImagesMapper {
	private final String baseUrl;

	public MediaImagesMapper(@Value("${tmdb.api.image-base-url}")String baseUrl) {
		this.baseUrl = baseUrl;
	}

	public MediaImageListDto mapToMediaImageList(List<MediaImage> imageList, Long tmdbId, MediaType mediaType) {
		if (imageList == null) {
			throw new NullPointerException();
		}

		List<ImageDto> backdrops = new ArrayList<>();
		List<ImageDto> logos = new ArrayList<>();
		List<ImageDto> posters = new ArrayList<>();

		for (MediaImage image : imageList) {
			switch (image.getImageType()) {
				case BACKDROPS -> backdrops.add(mapToImageDto(image));
				case LOGOS -> logos.add(mapToImageDto(image));
				case POSTERS -> posters.add(mapToImageDto(image));
			}
		}

		return new MediaImageListDto(
			tmdbId,
			mediaType,
			backdrops,
			logos,
			posters);
	}

	public List<MediaImage> mapTmdbMovieImagesResponse(TmdbMovieImagesResponse response, Language language) {
		return mapImages(response.id(), MediaType.MOVIE, language, response.backdrops(), response.posters(), response.logos());
	}

	public List<MediaImage> mapTmdbTvShowImagesResponse(TmdbTvShowImagesResponse response, Language language) {
		return mapImages(response.id(), MediaType.TV, language, response.backdrops(), response.posters(), response.logos());
	}

	private List<MediaImage> mapImages(Long tmdbId, MediaType mediaType, Language language, List<TmdbImage> backdrops,
	                                   List<TmdbImage> posters, List<TmdbImage> logos) {
		List<MediaImage> result = new ArrayList<>();
		addImages(result, backdrops, tmdbId, mediaType, language, MediaImageType.BACKDROPS);
		addImages(result, posters, tmdbId, mediaType, language, MediaImageType.POSTERS);
		addImages(result, logos, tmdbId, mediaType, language, MediaImageType.LOGOS);
		return result;
	}

	private void addImages(List<MediaImage> result, List<TmdbImage> images, Long tmdbId,
	                       MediaType mediaType, Language language, MediaImageType imageType) {
		if (images == null) {
			return;
		}
		for (TmdbImage image : images) {
			result.add(MediaImage.builder()
				.tmdbId(tmdbId)
				.mediaType(mediaType)
				.language(language)
				.imageType(imageType)
				.width(image.width())
				.height(image.height())
				.path(baseUrl + image.filePath())
				.build());
		}
	}

	private ImageDto mapToImageDto(MediaImage image) {
		return new ImageDto(
			image.getPath(),
			image.getHeight(),
			image.getWidth()
		);
	}
}
