package com.yahada.net.exception;

public class PersonNotFoundException extends RuntimeException {
	public PersonNotFoundException(String message) {
		super(message);
	}
}
