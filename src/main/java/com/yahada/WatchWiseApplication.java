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
		ConfigurableApplicationContext context = SpringApplication.run(WatchWiseApplication.class, args);

		MediaService mediaService = context.getBean("mediaService", MediaService.class);

		MovieDetailsDto movieDetailsDto = mediaService.getOrFetchMovieById(11L);

		System.out.println(movieDetailsDto);
	}
}
