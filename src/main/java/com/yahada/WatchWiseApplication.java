package com.yahada;

import com.yahada.integration.tmdb.TmdbConfig;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;


@SpringBootApplication
@EnableConfigurationProperties(TmdbConfig.class)
class WatchWiseApplication {
	public static void main(String[] args) {
	}
}
