package com.yahada.service.images;

import com.yahada.dto.images.ImageDto;
import com.yahada.dto.images.PersonImagesListDto;
import com.yahada.entity.images.PersonImage;
import com.yahada.integration.tmdb.TmdbClient;
import com.yahada.integration.tmdb.dto.images.TmdbImage;
import com.yahada.integration.tmdb.dto.images.TmdbPersonImagesResponse;
import com.yahada.integration.tmdb.exception.PersonNotFoundException;
import com.yahada.mapper.images.PersonImagesMapper;
import com.yahada.repository.images.PersonImagesRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PersonImagesServiceTest {
	private static final Long PERSON_ID = 42L;
	private static final String IMAGE_BASE_URL = "https://images.example.test";

	@Mock
	private PersonImagesRepository repository;
	@Mock
	private TmdbClient tmdbClient;
	@Captor
	private ArgumentCaptor<List<PersonImage>> savedImages;

	private PersonImagesService service;

	@BeforeEach
	void setUp() {
		service = new PersonImagesService(tmdbClient, new PersonImagesMapper(IMAGE_BASE_URL), repository);
	}

	@Test
	void returnsCachedProfilesWithoutFetchingOrWriting() {
		String cachedUrl = IMAGE_BASE_URL + "/cached.jpg";
		PersonImage image = new PersonImage();
		image.setTmdbId(PERSON_ID);
		image.setPath(cachedUrl);
		image.setHeight(900);
		image.setWidth(600);
		when(repository.findAllByTmdbId(PERSON_ID)).thenReturn(List.of(image));

		assertEquals(new PersonImagesListDto(PERSON_ID, List.of(new ImageDto(cachedUrl, 900, 600))),
			service.getOrFetchPersonImages(PERSON_ID));

		verifyNoInteractions(tmdbClient);
		verify(repository, never()).saveAll(any());
	}

	@Test
	void fetchesMissingProfilesAndSavesTheirOwnerPathsAndDimensions() {
		when(repository.findAllByTmdbId(PERSON_ID)).thenReturn(List.of());
		when(tmdbClient.getPersonImagesResponse(PERSON_ID)).thenReturn(new TmdbPersonImagesResponse(
			PERSON_ID, List.of(new TmdbImage("/front.jpg", 900, 600), new TmdbImage("/side.jpg", 750, 500))));
		when(repository.saveAll(any())).thenAnswer(call -> call.getArgument(0));

		List<ImageDto> expected = List.of(new ImageDto(IMAGE_BASE_URL + "/front.jpg", 900, 600), new ImageDto(IMAGE_BASE_URL + "/side.jpg", 750, 500));
		assertEquals(new PersonImagesListDto(PERSON_ID, expected), service.getOrFetchPersonImages(PERSON_ID));

		verify(tmdbClient).getPersonImagesResponse(PERSON_ID);
		verify(repository).saveAll(savedImages.capture());
		List<PersonImage> saved = savedImages.getValue();
		assertEquals(expected.size(), saved.size());
		for (int i = 0; i < saved.size(); i++) {
			PersonImage image = saved.get(i);
			assertEquals(PERSON_ID, image.getTmdbId());
			assertEquals(expected.get(i), new ImageDto(image.getPath(), image.getHeight(), image.getWidth()));
		}
	}

	@Test
	void returnsAnEmptyGalleryWhenTmdbHasNoProfiles() {
		when(repository.findAllByTmdbId(PERSON_ID)).thenReturn(List.of());
		when(tmdbClient.getPersonImagesResponse(PERSON_ID))
			.thenReturn(new TmdbPersonImagesResponse(PERSON_ID, List.of()));

		assertEquals(new PersonImagesListDto(PERSON_ID, List.of()), service.getOrFetchPersonImages(PERSON_ID));
		verify(tmdbClient).getPersonImagesResponse(PERSON_ID);
	}

	@Test
	void propagatesPersonNotFoundWithoutSavingImages() {
		when(repository.findAllByTmdbId(PERSON_ID)).thenReturn(List.of());
		when(tmdbClient.getPersonImagesResponse(PERSON_ID)).thenThrow(new PersonNotFoundException("Missing person"));

		assertThrows(PersonNotFoundException.class, () -> service.getOrFetchPersonImages(PERSON_ID));
		verify(repository, never()).saveAll(any());
	}
}
