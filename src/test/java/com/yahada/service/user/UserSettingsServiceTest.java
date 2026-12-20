package com.yahada.service.user;

import com.yahada.entity.user.Language;
import com.yahada.entity.user.UserSettings;
import com.yahada.repository.user.LanguageRepository;
import com.yahada.repository.user.UserSettingsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class UserSettingsServiceTest {
	private UserSettingsRepository userSettingsRepository;
	private LanguageRepository languageRepository;
	private UserSettingsService userSettingsService;

	@BeforeEach
	void setUp() {
		userSettingsRepository = mock(UserSettingsRepository.class);
		languageRepository = mock(LanguageRepository.class);
		userSettingsService = new UserSettingsService(userSettingsRepository, languageRepository);
	}

	@Test
	void updatesAndPersistsTheUsersLanguage() {
		Long userId = 1L;
		Language language = new Language(2L, "ru-RU");
		UserSettings settings = new UserSettings();
		settings.setId(userId);

		when(userSettingsRepository.findById(userId)).thenReturn(Optional.of(settings));
		when(languageRepository.findById(language.getId())).thenReturn(Optional.of(language));

		userSettingsService.updateLanguage(userId, language.getId());

		assertEquals(language, settings.getLanguage());
		verify(userSettingsRepository).save(settings);
	}

	@Test
	void rejectsUnknownUserSettings() {
		when(userSettingsRepository.findById(99L)).thenReturn(Optional.empty());

		assertThrows(IllegalArgumentException.class, () -> userSettingsService.updateLanguage(99L, 1L));
		verifyNoInteractions(languageRepository);
	}

	@Test
	void rejectsUnknownLanguage() {
		UserSettings settings = new UserSettings();
		settings.setId(1L);
		when(userSettingsRepository.findById(1L)).thenReturn(Optional.of(settings));
		when(languageRepository.findById(99L)).thenReturn(Optional.empty());

		assertThrows(IllegalArgumentException.class, () -> userSettingsService.updateLanguage(1L, 99L));
	}
}