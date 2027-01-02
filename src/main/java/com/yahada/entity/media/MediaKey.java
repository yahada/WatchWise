package com.yahada.entity.media;

import com.yahada.entity.enums.MediaType;

public record MediaKey(Long tmdbId, MediaType mediaType) {
	public static MediaKey from(Media media) {
		return new MediaKey(media.getTmdbId(), media.getMediaType());
	}
}
