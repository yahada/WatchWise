package com.yahada.integration.tmdb;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "tmdb.api")
public class TmdbConfig {
	private String baseUrl;
	private String apiKey;
}