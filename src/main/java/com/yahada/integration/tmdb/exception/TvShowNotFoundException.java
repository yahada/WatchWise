package com.yahada.integration.tmdb.exception;

public class TvShowNotFoundException extends RuntimeException {
	public TvShowNotFoundException(String message) {
		super(message);
	}
}
