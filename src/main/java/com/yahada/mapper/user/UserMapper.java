package com.yahada.mapper.user;

import com.yahada.dto.user.RegisterUserRequest;
import com.yahada.entity.user.Language;
import com.yahada.entity.user.User;
import com.yahada.entity.user.UserSettings;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {
	public User mapToUser(RegisterUserRequest request, String passwordHash, Language language) {
		User user = User.builder()
			            .username(request.username())
			            .email(request.email())
			            .passwordHash(passwordHash)
			            .build();

		UserSettings settings = new UserSettings();
		settings.setUser(user);
		settings.setLanguage(language);
		user.setSettings(settings);

		return user;
	}
}
