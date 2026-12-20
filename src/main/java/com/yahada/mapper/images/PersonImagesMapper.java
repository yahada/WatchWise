package com.yahada.mapper.images;

import com.yahada.dto.images.ImageDto;
import com.yahada.dto.images.PersonImagesListDto;
import com.yahada.entity.images.PersonImage;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PersonImagesMapper {
	public PersonImagesListDto mapToPersonImageList(List<PersonImage> imageList, Long tmdbId) {
		List<ImageDto> imageDtos = imageList.stream()
			                           .map(this::mapToImageDto)
			                           .toList();
		return new PersonImagesListDto(tmdbId, imageDtos);
	}

	private ImageDto mapToImageDto(PersonImage image) {
		return new ImageDto(
			image.getPath(),
			image.getHeight(),
			image.getWidth()
		);
	}
}
