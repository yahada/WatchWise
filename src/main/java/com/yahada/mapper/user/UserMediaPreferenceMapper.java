package com.yahada.mapper.user;

import com.yahada.entity.enums.Preference;
import com.yahada.entity.media.Media;
import com.yahada.entity.user.UserMediaPreference;
import org.springframework.stereotype.Component;

@Component
public class UserMediaPreferenceMapper {
	public UserMediaPreference mapToUserMediaPreference(Media media, Long userId, Preference preference) {
		UserMediaPreference result = new UserMediaPreference();
		result.setUserId(userId);
		result.setTmdbId(media.getTmdbId());
		result.setMediaType(media.getMediaType());
		result.setPreference(preference);
		return result;
	}
}
