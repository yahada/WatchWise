package com.yahada.dto.images;

import java.util.List;

public record PersonImagesListDto(
	Long tmdbId,
	List<ImageDto> profiles) {
}
