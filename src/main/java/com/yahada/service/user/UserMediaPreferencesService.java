package com.yahada.service.user;

import com.yahada.dto.media.MediaShortInfoDto;
import com.yahada.dto.media.MovieDetailsDto;
import com.yahada.dto.media.TvShowDetailsDto;
import com.yahada.entity.enums.MediaType;
import com.yahada.entity.enums.Preference;
import com.yahada.entity.media.Media;
import com.yahada.entity.media.MediaKey;
import com.yahada.entity.user.Language;
import com.yahada.entity.user.UserMediaPreference;
import com.yahada.mapper.media.MediaMapper;
import com.yahada.mapper.user.UserMediaPreferenceMapper;
import com.yahada.repository.media.MediaRepository;
import com.yahada.repository.user.UserMediaPreferencesRepository;
import com.yahada.service.media.MediaService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class UserMediaPreferencesService {
	private final UserMediaPreferencesRepository preferencesRepository;
	private final UserSettingsService userSettingsService;
	private final MediaRepository mediaRepository;
	private final MediaMapper mediaMapper;
	private final UserMediaPreferenceMapper preferenceMapper;
	private final MediaService mediaService;

	public UserMediaPreferencesService(UserMediaPreferencesRepository preferencesRepository,
	                                  UserSettingsService userSettingsService,
	                                  MediaRepository mediaRepository,
	                                  MediaMapper mediaMapper,
	                                  UserMediaPreferenceMapper preferenceMapper,
	                                  MediaService mediaService) {
		this.mediaService = mediaService;
		this.preferencesRepository = preferencesRepository;
		this.userSettingsService = userSettingsService;
		this.mediaRepository = mediaRepository;
		this.mediaMapper = mediaMapper;
		this.preferenceMapper = preferenceMapper;
	}

	public List<MediaShortInfoDto> getMediaByPreference(Long userId, Preference preferenceType) {
		List<UserMediaPreference> preferences =
			preferencesRepository.findAllByUserIdAndPreference(userId, preferenceType);
		if (preferences.isEmpty()) {
			return List.of();
		}
		Language language = userSettingsService.getUserLanguage(userId);
		Set<Long> tmdbIds = preferences.stream()
			.map(UserMediaPreference::getTmdbId)
			.collect(Collectors.toSet());
		Map<MediaKey, Media> cached = mediaRepository.findAllByTmdbIdInAndLanguageId(tmdbIds, language.getId())
			.stream()
			.collect(Collectors.toMap(MediaKey::from, media -> media));

		return preferences.stream()
			.map(preference -> {
				MediaKey key = new MediaKey(preference.getTmdbId(), preference.getMediaType());
				Media media = cached.get(key);
				return media != null ? mediaMapper.mapToShortInfo(media) : fetchLocalizedMedia(key, userId);
			})
			.toList();
	}

	private MediaShortInfoDto fetchLocalizedMedia(MediaKey key, Long userId) {
		return switch (key.mediaType()) {
			case MOVIE -> {
				MovieDetailsDto movie = mediaService.getOrFetchMovieById(key.tmdbId(), userId);
				yield new MediaShortInfoDto(key.tmdbId(), key.mediaType(), movie.title(), movie.fullPosterUrl(), movie.voteAverage());
			}
			case TV -> {
				TvShowDetailsDto show = mediaService.getOrFetchTvShowById(key.tmdbId(), userId);
				yield new MediaShortInfoDto(key.tmdbId(), key.mediaType(), show.name(), show.fullPosterPath(), show.voteAverage());
			}
		};
	}

	public void addMediaByPreference(Long userId, Long tmdbId, MediaType mediaType, Preference preference) {
		Optional<UserMediaPreference> existing =
			preferencesRepository.findByUserIdAndMediaTypeAndTmdbId(userId, mediaType, tmdbId);
		if (existing.isPresent()) {
			UserMediaPreference entry = existing.get();
			if (entry.getPreference() != preference) {
				entry.setPreference(preference);
				preferencesRepository.save(entry);
			}
			return;
		}

		Language language = userSettingsService.getUserLanguage(userId);
		Media media = mediaService.getOrFetchMediaSummary(tmdbId, mediaType, language);
		UserMediaPreference entry = preferenceMapper.mapToUserMediaPreference(media, userId, preference);
		preferencesRepository.save(entry);
	}

	public void deleteMediaByPreference(Long userId, Long tmdbId, MediaType mediaType, Preference preference) {
		preferencesRepository
			.findByUserIdAndMediaTypeAndTmdbIdAndPreference(userId, mediaType, tmdbId, preference)
			.ifPresent(preferencesRepository::delete);
	}
}
