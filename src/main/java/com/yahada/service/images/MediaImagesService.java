package com.yahada.service.images;

import com.yahada.dto.images.MediaImageListDto;
import com.yahada.integration.tmdb.TmdbClient;
import com.yahada.mapper.images.MediaImagesMapper;
import com.yahada.repository.images.MediaImagesRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
class MediaImagesService {
	private final MediaImagesRepository mediaImagesRepository;
	private final MediaImagesMapper mediaImagesMapper;
	private final TmdbClient tmdbClient;

	public MediaImagesService(MediaImagesRepository mediaImagesRepository, MediaImagesMapper mediaImagesMapper, TmdbClient tmdbClient) {
		this.mediaImagesRepository = mediaImagesRepository;
		this.mediaImagesMapper = mediaImagesMapper;
		this.tmdbClient = tmdbClient;
	}
//
//	List<MediaImageListDto> getOrFetchMediaImages(Long tmdbId) {
//
//	}
}
