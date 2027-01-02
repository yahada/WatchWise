package com.yahada.dto.user;

import com.yahada.entity.enums.Role;

public record UserDto(
	Long id,
	String username,
	String email,
	Role role) {
}
