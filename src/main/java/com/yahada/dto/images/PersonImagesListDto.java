package com.yahada.dto.images;

import java.util.List;

public record PersonImagesListDto(
	Integer tmdbId,
	List<ImageDto> profiles) {
}
