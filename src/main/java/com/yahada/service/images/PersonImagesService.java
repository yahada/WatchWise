package com.yahada.service.images;

import com.yahada.dto.images.PersonImagesListDto;
import com.yahada.entity.images.PersonImage;
import com.yahada.integration.tmdb.TmdbClient;
import com.yahada.integration.tmdb.dto.images.TmdbPersonImagesResponse;
import com.yahada.mapper.images.PersonImagesMapper;
import com.yahada.repository.images.PersonImagesRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
class PersonImagesService {
	private final TmdbClient client;
	private final PersonImagesMapper personImagesMapper;
	private final PersonImagesRepository personImagesRepository;

	public PersonImagesService(TmdbClient client,
	                           PersonImagesMapper personImagesMapper,
	                           PersonImagesRepository personImagesRepository) {
		this.client = client;
		this.personImagesMapper = personImagesMapper;
		this.personImagesRepository = personImagesRepository;
	}

	public PersonImagesListDto getOrFetchPersonImages(Long tmdbId) {
		List<PersonImage> personImageList = personImagesRepository.findAllByTmdbId(tmdbId);
		if (personImageList.isEmpty()) {
			personImageList = savePersonImages(tmdbId);
		}
		return personImagesMapper.mapToPersonImageList(tmdbId, personImageList);
	}

	private List<PersonImage> savePersonImages(Long tmdbId) {
		TmdbPersonImagesResponse response = client.getPersonImagesResponse(tmdbId);
		List<PersonImage> images = personImagesMapper.mapTmdbPersonImagesResponse(response);

		return personImagesRepository.saveAll(images);
	}

}
