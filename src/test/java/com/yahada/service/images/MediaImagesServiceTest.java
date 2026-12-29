package com.yahada.service.images;

import com.yahada.dto.images.ImageDto;
import com.yahada.dto.images.MediaImageListDto;
import com.yahada.entity.enums.MediaImageType;
import com.yahada.entity.enums.MediaType;
import com.yahada.entity.images.MediaImage;
import com.yahada.entity.user.Language;
import com.yahada.integration.tmdb.TmdbClient;
import com.yahada.integration.tmdb.dto.images.TmdbImage;
import com.yahada.integration.tmdb.dto.images.TmdbMovieImagesResponse;
import com.yahada.integration.tmdb.dto.images.TmdbTvShowImagesResponse;
import com.yahada.integration.tmdb.exception.MovieNotFoundException;
import com.yahada.integration.tmdb.exception.TvShowNotFoundException;
import com.yahada.mapper.images.MediaImagesMapper;
import com.yahada.repository.images.MediaImagesRepository;
import com.yahada.service.user.UserSettingsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MediaImagesServiceTest {
	private static final Long MEDIA_ID = 42L;
	private static final Long USER_ID = 7L;
	private static final Language LANGUAGE = new Language(2L, "ru-RU");
	private static final String BASE_URL = "https://images.example.test";

	@Mock private MediaImagesRepository repository;
	@Mock private TmdbClient tmdbClient;
	@Mock private UserSettingsService settings;
	@Captor private ArgumentCaptor<List<MediaImage>> savedImages;

	private MediaImagesService service;

	@BeforeEach
	void setUp() {
		service = new MediaImagesService(repository, new MediaImagesMapper(BASE_URL), tmdbClient, settings);
		when(settings.getUserLanguage(USER_ID)).thenReturn(LANGUAGE);
	}

	@ParameterizedTest
	@EnumSource(MediaType.class)
	void returnsCachedPosterWithoutFetchingOrWriting(MediaType type) {
		String url = BASE_URL + "/cached.jpg";
		MediaImage poster = new MediaImage();
		poster.setTmdbId(MEDIA_ID);
		poster.setMediaType(type);
		poster.setLanguage(LANGUAGE);
		poster.setImageType(MediaImageType.POSTERS);
		poster.setPath(url);
		poster.setHeight(900);
		poster.setWidth(600);
		stubCache(type, List.of(poster));

		assertEquals(new MediaImageListDto(MEDIA_ID, type, List.of(), List.of(), List.of(new ImageDto(url, 900, 600))),
			getImages(type));

		verifyNoInteractions(tmdbClient);
		verify(repository, never()).saveAll(any());
	}

	@ParameterizedTest
	@EnumSource(MediaType.class)
	void fetchesLocalizedImagesAndSavesEachCategoryWithItsDimensions(MediaType type) {
		stubCache(type, List.of());
		List<TmdbImage> backdrops = List.of(new TmdbImage("/back.jpg", 720, 1280));
		List<TmdbImage> logos = List.of(new TmdbImage("/logo.png", 100, 300));
		List<TmdbImage> posters = List.of(new TmdbImage("/poster.jpg", 900, 600));
		stubTmdb(type, backdrops, logos, posters);
		when(repository.saveAll(any())).thenAnswer(call -> call.getArgument(0));

		ImageDto backdrop = new ImageDto(BASE_URL + "/back.jpg", 720, 1280);
		ImageDto logo = new ImageDto(BASE_URL + "/logo.png", 100, 300);
		ImageDto poster = new ImageDto(BASE_URL + "/poster.jpg", 900, 600);
		assertEquals(new MediaImageListDto(MEDIA_ID, type, List.of(backdrop), List.of(logo), List.of(poster)),
			getImages(type));

		verifySingleTmdbRequest(type);
		verify(repository).saveAll(savedImages.capture());
		List<MediaImage> saved = savedImages.getValue();
		assertEquals(3, saved.size());
		Map<MediaImageType, ImageDto> byCategory = new EnumMap<>(MediaImageType.class);
		for (MediaImage image : saved) {
			assertEquals(MEDIA_ID, image.getTmdbId());
			assertEquals(type, image.getMediaType());
			assertEquals(LANGUAGE.getId(), image.getLanguage().getId());
			byCategory.put(image.getImageType(), new ImageDto(image.getPath(), image.getHeight(), image.getWidth()));
		}
		assertEquals(Map.of(MediaImageType.BACKDROPS, backdrop, MediaImageType.LOGOS, logo, MediaImageType.POSTERS, poster),
			byCategory);
	}

	@ParameterizedTest
	@EnumSource(MediaType.class)
	void returnsThreeEmptyListsWhenTmdbHasNoImages(MediaType type) {
		stubCache(type, List.of());
		stubTmdb(type, List.of(), List.of(), List.of());

		assertEquals(new MediaImageListDto(MEDIA_ID, type, List.of(), List.of(), List.of()),
			getImages(type));
		verifySingleTmdbRequest(type);
	}

	@Test
	void propagatesMovieNotFoundWithoutSaving() {
		stubCache(MediaType.MOVIE, List.of());
		when(tmdbClient.getMovieImagesResponse(MEDIA_ID, LANGUAGE.getCode()))
			.thenThrow(new MovieNotFoundException("Missing movie"));

		assertThrows(MovieNotFoundException.class, () -> service.getOrFetchMovieImages(MEDIA_ID, USER_ID));
		verify(repository, never()).saveAll(any());
	}

	@Test
	void propagatesTvShowNotFoundWithoutSaving() {
		stubCache(MediaType.TV, List.of());
		when(tmdbClient.getTvShowImagesResponse(MEDIA_ID, LANGUAGE.getCode()))
			.thenThrow(new TvShowNotFoundException("Missing show"));

		assertThrows(TvShowNotFoundException.class, () -> service.getOrFetchTvShowImages(MEDIA_ID, USER_ID));
		verify(repository, never()).saveAll(any());
	}

	private MediaImageListDto getImages(MediaType type) {
		return switch (type) {
			case MOVIE -> service.getOrFetchMovieImages(MEDIA_ID, USER_ID);
			case TV -> service.getOrFetchTvShowImages(MEDIA_ID, USER_ID);
		};
	}

	private void stubCache(MediaType type, List<MediaImage> images) {
		when(repository.getMediaImagesByTmdbIdAndMediaTypeAndLanguageId(MEDIA_ID, type, LANGUAGE.getId())).thenReturn(images);
	}

	private void stubTmdb(MediaType type, List<TmdbImage> backdrops, List<TmdbImage> logos, List<TmdbImage> posters) {
		switch (type) {
			case MOVIE -> when(tmdbClient.getMovieImagesResponse(MEDIA_ID, LANGUAGE.getCode()))
				.thenReturn(new TmdbMovieImagesResponse(MEDIA_ID, backdrops, logos, posters));
			case TV -> when(tmdbClient.getTvShowImagesResponse(MEDIA_ID, LANGUAGE.getCode()))
				.thenReturn(new TmdbTvShowImagesResponse(MEDIA_ID, backdrops, logos, posters));
		}
	}

	private void verifySingleTmdbRequest(MediaType type) {
		switch (type) {
			case MOVIE -> verify(tmdbClient).getMovieImagesResponse(MEDIA_ID, LANGUAGE.getCode());
			case TV -> verify(tmdbClient).getTvShowImagesResponse(MEDIA_ID, LANGUAGE.getCode());
		}
		verifyNoMoreInteractions(tmdbClient);
	}
}
