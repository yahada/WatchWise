package com.yahada.service.user;

import com.yahada.entity.user.Language;
import com.yahada.entity.user.UserSettings;
import com.yahada.repository.user.LanguageRepository;
import com.yahada.repository.user.UserSettingsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserSettingsService {
	private final UserSettingsRepository userSettingsRepository;
	private final LanguageRepository languageRepository;

	public UserSettingsService(UserSettingsRepository userSettingsRepository, LanguageRepository languageRepository) {
		this.userSettingsRepository = userSettingsRepository;
		this.languageRepository = languageRepository;
	}

	@Transactional(readOnly = true)
	public Language getUserLanguage(Long userId) {
		return userSettingsRepository
			       .findById(userId)
			       .map(UserSettings::getLanguage)
			       .filter(language -> language.getCode() != null && !language.getCode().isBlank())
			       .orElseThrow(() -> new IllegalArgumentException(
				       "Language settings not found for user " + userId
			       ));
	}

	@Transactional
	public void updateLanguage(Long userId, Long languageId) {
		UserSettings settings = userSettingsRepository.findById(userId)
			                        .orElseThrow(() -> new IllegalArgumentException("Settings not found for user " + userId));
		Language language = languageRepository.findById(languageId)
			                    .orElseThrow(() -> new IllegalArgumentException("Language not found: " + languageId));

		settings.setLanguage(language);
		userSettingsRepository.save(settings);
	}
}