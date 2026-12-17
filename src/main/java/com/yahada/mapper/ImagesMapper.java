package com.yahada.mapper;

import com.yahada.dto.images.ImageDto;
import com.yahada.dto.images.MediaImageListDto;
import com.yahada.dto.images.PersonImagesListDto;
import com.yahada.entity.enums.MediaType;
import com.yahada.entity.images.MediaImage;
import com.yahada.entity.images.PersonImage;

import java.util.ArrayList;
import java.util.List;

public class ImagesMapper {
	public MediaImageListDto mapToMediaImageList(List<MediaImage> imageList, Long tmdbId, MediaType mediaType) {
		if (imageList == null) {
			throw new NullPointerException();
		}

		List<ImageDto> backdrops = new ArrayList<>();
		List<ImageDto> logos = new ArrayList<>();
		List<ImageDto> posters = new ArrayList<>();

		for (MediaImage image: imageList) {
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

	public PersonImagesListDto mapToPersonImageList(List<PersonImage> imageList, Long tmdbId) {
		List<ImageDto> imageDtos = imageList.stream()
			                           .map(this::mapToImageDto)
			                           .toList();
		return new PersonImagesListDto(tmdbId, imageDtos);
	}


	private ImageDto mapToImageDto(MediaImage image) {
		return new ImageDto(
			image.getPath(),
			image.getHeight(),
			image.getWidth()
		);
	}

	private ImageDto mapToImageDto(PersonImage image) {
		return new ImageDto(
			image.getPath(),
			image.getHeight(),
			image.getWidth()
		);
	}
}
