package com.yahada.service.user;

import com.yahada.dto.user.RegisterUserRequest;
import com.yahada.dto.user.UserDto;
import com.yahada.entity.user.UserSettings;
import com.yahada.repository.user.UserRepository;
import com.yahada.repository.user.UserSettingsRepository;
import org.springframework.stereotype.Service;

@Service
public class UserService {
	private final UserRepository userRepository;
	private final UserSettingsRepository userSettingsRepository;


	public UserService(UserRepository userRepository, UserSettingsRepository userSettingsRepository) {
		this.userRepository = userRepository;
		this.userSettingsRepository = userSettingsRepository;
	}

	public UserDto registerUser(RegisterUserRequest request) {

	}
}
