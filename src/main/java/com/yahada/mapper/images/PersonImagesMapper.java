package com.yahada.mapper.images;

import com.yahada.dto.images.ImageDto;
import com.yahada.dto.images.PersonImagesListDto;
import com.yahada.entity.images.PersonImage;
import com.yahada.integration.tmdb.dto.images.TmdbImage;
import com.yahada.integration.tmdb.dto.images.TmdbPersonImagesResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class PersonImagesMapper {
	private final String baseUrl;

	public PersonImagesMapper(@Value("${tmdb.api.image-base-url}") String baseUrl) {
		this.baseUrl = baseUrl;
	}

	public PersonImagesListDto mapToPersonImageList( Long tmdbId, List<PersonImage> imageList) {
		List<ImageDto> imageDtos = imageList.stream()
			                           .map(this::mapToImageDto)
			                           .toList();
		return new PersonImagesListDto(tmdbId, imageDtos);
	}


	public List<PersonImage> mapTmdbPersonImagesResponse(TmdbPersonImagesResponse response) {
		List<PersonImage> personImageList = new ArrayList<>();

		for (TmdbImage image : response.profiles()) {
			PersonImage personImage = mapToPersonImage(image);
			personImage.setTmdbId(response.id());
			personImageList.add(personImage);
		}

		return personImageList;
	}


	private ImageDto mapToImageDto(PersonImage image) {
		return new ImageDto(
			image.getPath(),
			image.getHeight(),
			image.getWidth()
		);
	}

	private PersonImage mapToPersonImage(TmdbImage tmdbImage) {
		return PersonImage.builder()
			       .width(tmdbImage.width())
			       .height(tmdbImage.height())
			       .path(getFullFilePath(tmdbImage.filePath()))
			       .build();
	}

	private String getFullFilePath(String shortPath) {
		return baseUrl + shortPath;
	}
}
