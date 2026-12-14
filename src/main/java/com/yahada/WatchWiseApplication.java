package com.yahada;

import com.yahada.config.TmdbConfig;
import com.yahada.dto.media.MovieDetailsDto;
import com.yahada.service.MediaService;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
@EnableConfigurationProperties(TmdbConfig.class)
class WatchWiseApplication {
	public static void main(String[] args) {
	}
}
