package com.yahada.dto.user;

public record RegisterUserRequest(
	String username,
	String email,
	String password) {
}
