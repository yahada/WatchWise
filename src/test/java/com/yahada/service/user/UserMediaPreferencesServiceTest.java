package com.yahada.service.user;

import com.yahada.dto.media.MediaShortInfoDto;
import com.yahada.dto.media.MovieDetailsDto;
import com.yahada.dto.media.TvShowDetailsDto;
import com.yahada.entity.enums.MediaType;
import com.yahada.entity.enums.Preference;
import com.yahada.entity.media.Media;
import com.yahada.entity.user.Language;
import com.yahada.entity.user.UserMediaPreference;
import com.yahada.mapper.media.MediaMapper;
import com.yahada.mapper.user.UserMediaPreferenceMapper;
import com.yahada.repository.media.MediaRepository;
import com.yahada.repository.user.UserMediaPreferencesRepository;
import com.yahada.service.media.MediaService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserMediaPreferencesServiceTest {
	private static final Long USER_ID = 7L;
	private static final Language LANGUAGE = new Language(2L, "ru-RU");
	private static final String IMAGE_BASE_URL = "https://images.example.test";

	@Mock private UserMediaPreferencesRepository preferences;
	@Mock private UserSettingsService settings;
	@Mock private MediaRepository mediaRepository;
	@Mock private MediaService mediaService;
	@Spy private MediaMapper mediaMapper = new MediaMapper(IMAGE_BASE_URL);
	@Spy private UserMediaPreferenceMapper preferenceMapper = new UserMediaPreferenceMapper();
	@InjectMocks private UserMediaPreferencesService service;

	@ParameterizedTest
	@EnumSource(MediaType.class)
	void addsPreferenceUsingExternalMediaId(MediaType type) {
		Media media = media(42L, type, "Название", null);
		media.setId(100L);
		when(settings.getUserLanguage(USER_ID)).thenReturn(LANGUAGE);
		when(mediaService.getOrFetchMediaSummary(42L, type, LANGUAGE)).thenReturn(media);

		service.addMediaByPreference(USER_ID, 42L, type, Preference.LIKED);

		var saved = ArgumentCaptor.forClass(UserMediaPreference.class);
		verify(preferences).save(saved.capture());
		assertThat(saved.getValue().getUserId()).isEqualTo(USER_ID);
		assertThat(saved.getValue().getTmdbId()).isEqualTo(42L);
		assertThat(saved.getValue().getMediaType()).isEqualTo(type);
		assertThat(saved.getValue().getPreference()).isEqualTo(Preference.LIKED);
	}

	@ParameterizedTest
	@EnumSource(Preference.class)
	void reusesExistingPreference(Preference requested) {
		UserMediaPreference existing = entry(42L, MediaType.MOVIE, Preference.LIKED);
		when(preferences.findByUserIdAndMediaTypeAndTmdbId(USER_ID, MediaType.MOVIE, 42L))
			.thenReturn(Optional.of(existing));

		service.addMediaByPreference(USER_ID, 42L, MediaType.MOVIE, requested);

		assertThat(existing.getPreference()).isEqualTo(requested);
		verify(preferences, org.mockito.Mockito.times(requested == Preference.LIKED ? 0 : 1)).save(existing);
		verifyNoInteractions(settings, mediaService);
	}

	@Test
	void deletesMatchingPreference() {
		UserMediaPreference existing = entry(42L, MediaType.MOVIE, Preference.LIKED);
		when(preferences.findByUserIdAndMediaTypeAndTmdbIdAndPreference(USER_ID, MediaType.MOVIE, 42L, Preference.LIKED))
			.thenReturn(Optional.of(existing));

		service.deleteMediaByPreference(USER_ID, 42L, MediaType.MOVIE, Preference.LIKED);

		verify(preferences).delete(existing);
		verifyNoInteractions(settings, mediaRepository, mediaService);
	}

	@Test
	void skipsDeletionWhenRequestedPreferenceIsAbsent() {
		when(preferences.findByUserIdAndMediaTypeAndTmdbIdAndPreference(USER_ID, MediaType.TV, 42L, Preference.DISLIKED))
			.thenReturn(Optional.empty());

		service.deleteMediaByPreference(USER_ID, 42L, MediaType.TV, Preference.DISLIKED);

		verify(preferences).findByUserIdAndMediaTypeAndTmdbIdAndPreference(USER_ID, MediaType.TV, 42L, Preference.DISLIKED);
		verify(preferences, never()).delete(any(UserMediaPreference.class));
		verifyNoInteractions(settings, mediaRepository, mediaService);
	}

	@Test
	void returnsEmptyListWhenUserHasNoMatchingPreferences() {
		when(preferences.findAllByUserIdAndPreference(USER_ID, Preference.LIKED)).thenReturn(List.of());

		assertThat(service.getMediaByPreference(USER_ID, Preference.LIKED)).isEmpty();

		verify(preferences).findAllByUserIdAndPreference(USER_ID, Preference.LIKED);
		verifyNoInteractions(mediaRepository, mediaService);
	}

	@ParameterizedTest
	@EnumSource(Preference.class)
	void returnsMatchingMoviesAndShowsFromOneLocalizedLookup(Preference preference) {
		when(preferences.findAllByUserIdAndPreference(USER_ID, preference)).thenReturn(List.of(
			entry(42L, MediaType.MOVIE, preference),
			entry(42L, MediaType.TV, preference),
			entry(80L, MediaType.TV, preference)
		));
		when(settings.getUserLanguage(USER_ID)).thenReturn(LANGUAGE);
		when(mediaRepository.findAllByTmdbIdInAndLanguageId(
			argThat(ids -> Set.copyOf(ids).equals(Set.of(42L, 80L))), eq(LANGUAGE.getId())
		)).thenReturn(List.of(
			media(80L, MediaType.MOVIE, "Фильм вне списка", null),
			media(80L, MediaType.TV, "Сериал без постера", null),
			media(42L, MediaType.TV, "Сериал", "/show.jpg"),
			media(42L, MediaType.MOVIE, "Фильм", "/movie.jpg")
		));

		List<MediaShortInfoDto> result = service.getMediaByPreference(USER_ID, preference);

		assertThat(result).containsExactlyInAnyOrder(
			new MediaShortInfoDto(42L, MediaType.MOVIE, "Фильм", IMAGE_BASE_URL + "/movie.jpg", 8.0),
			new MediaShortInfoDto(42L, MediaType.TV, "Сериал", IMAGE_BASE_URL + "/show.jpg", 8.0),
			new MediaShortInfoDto(80L, MediaType.TV, "Сериал без постера", null, 8.0)
		);
		verify(mediaRepository).findAllByTmdbIdInAndLanguageId(
			argThat(ids -> Set.copyOf(ids).equals(Set.of(42L, 80L))), eq(LANGUAGE.getId()));
		verifyNoInteractions(mediaService);
	}

	@ParameterizedTest
	@EnumSource(MediaType.class)
	void loadsMissingLocalizationForTheSelectedMediaType(MediaType type) {
		Long tmdbId = 42L;
		when(preferences.findAllByUserIdAndPreference(USER_ID, Preference.LIKED))
			.thenReturn(List.of(entry(tmdbId, type, Preference.LIKED)));
		when(settings.getUserLanguage(USER_ID)).thenReturn(LANGUAGE);
		when(mediaRepository.findAllByTmdbIdInAndLanguageId(
			argThat(ids -> ids.contains(tmdbId)), eq(LANGUAGE.getId())
		)).thenReturn(List.of());

		String url = IMAGE_BASE_URL + "/localized.jpg";
		switch (type) {
			case MOVIE -> when(mediaService.getOrFetchMovieById(tmdbId, USER_ID)).thenReturn(
				new MovieDetailsDto(tmdbId, "Перевод", null, null, url, null, null, 7.5,
					Set.of(), List.of(), List.of(), List.of(), List.of()));
			case TV -> when(mediaService.getOrFetchTvShowById(tmdbId, USER_ID)).thenReturn(
				new TvShowDetailsDto(tmdbId, "Перевод", null, null, url, null, null, null, 7.5,
					Set.of(), List.of(), List.of(), List.of(), List.of()));
		}

		assertThat(service.getMediaByPreference(USER_ID, Preference.LIKED))
			.containsExactly(new MediaShortInfoDto(tmdbId, type, "Перевод", url, 7.5));
	}

	@Test
	void onlyFetchesTheMissingTranslationWhenAnotherCardIsCached() {
		Long tmdbId = 42L;
		when(preferences.findAllByUserIdAndPreference(USER_ID, Preference.LIKED)).thenReturn(List.of(
			entry(tmdbId, MediaType.MOVIE, Preference.LIKED),
			entry(tmdbId, MediaType.TV, Preference.LIKED)
		));
		when(settings.getUserLanguage(USER_ID)).thenReturn(LANGUAGE);
		when(mediaRepository.findAllByTmdbIdInAndLanguageId(Set.of(tmdbId), LANGUAGE.getId()))
			.thenReturn(List.of(media(tmdbId, MediaType.MOVIE, "Фильм из кэша", "/movie.jpg")));
		String showPoster = IMAGE_BASE_URL + "/show.jpg";
		when(mediaService.getOrFetchTvShowById(tmdbId, USER_ID)).thenReturn(
			new TvShowDetailsDto(tmdbId, "Перевод сериала", null, null, showPoster, null, null, null, 7.5,
				Set.of(), List.of(), List.of(), List.of(), List.of()));

		assertThat(service.getMediaByPreference(USER_ID, Preference.LIKED)).containsExactlyInAnyOrder(
			new MediaShortInfoDto(tmdbId, MediaType.MOVIE, "Фильм из кэша", IMAGE_BASE_URL + "/movie.jpg", 8.0),
			new MediaShortInfoDto(tmdbId, MediaType.TV, "Перевод сериала", showPoster, 7.5)
		);
		verify(mediaService).getOrFetchTvShowById(tmdbId, USER_ID);
		verifyNoMoreInteractions(mediaService);
	}

	private static UserMediaPreference entry(Long tmdbId, MediaType type, Preference preference) {
		UserMediaPreference entry = new UserMediaPreference();
		entry.setUserId(USER_ID);
		entry.setTmdbId(tmdbId);
		entry.setMediaType(type);
		entry.setPreference(preference);
		return entry;
	}

	private static Media media(Long tmdbId, MediaType type, String title, String path) {
		return Media.builder()
			.tmdbId(tmdbId).mediaType(type).language(LANGUAGE)
			.title(title).posterPath(path).voteAverage(8.0)
			.build();
	}
}
