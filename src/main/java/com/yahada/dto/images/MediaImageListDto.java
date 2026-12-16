package com.yahada.dto.images;

import com.yahada.entity.enums.MediaType;

import java.util.List;

public record MediaImageListDto(
	Integer tmdbId,
	MediaType mediaType,
	List<ImageDto> backdrops,
	List<ImageDto> logos,
	List<ImageDto> posters) {
}
