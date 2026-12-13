package com.yahada.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@ConfigurationProperties(prefix = "tmdb.api")
public class TmdbConfig {
	private String baseUrl;
	private String apiKey;
}