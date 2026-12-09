package com.yahada.mapper;

import com.yahada.dto.MediaShortInfo;
import com.yahada.entity.Media;
import com.yahada.entity.MediaType;
import com.yahada.net.tmdb.dto.responses.TmdbMovieResponse;
import com.yahada.net.tmdb.dto.responses.TmdbTvShowResponse;
import com.yahada.net.tmdb.dto.search.SearchResult;
import com.yahada.net.tmdb.dto.search.TmdbMovieSearchResult;
import com.yahada.net.tmdb.dto.search.TmdbTvSearchResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class MediaMapper {

	private final String imageBaseUrl;

	public MediaMapper(@Value("${tmdb.api.image-base-url}") String imageBaseUrl) {
		this.imageBaseUrl = imageBaseUrl;
	}

	public Media mapToMedia(TmdbMovieResponse response) {
		return Media.builder()
			       .tmdbId(response.id())
			       .mediaType(MediaType.MOVIE)
			       .title(response.title())
			       .originalTitle(response.originalTitle())
			       .overview(response.overview())
			       .posterPath(response.posterPath())
			       .releaseDate(parseDate(response.releaseDate()))
			       .runtime(response.runtime())
			       .voteAverage(response.voteAverage())
			       .build();
	}

	public Media mapToMedia(TmdbTvShowResponse response) {
		return Media.builder()
			       .tmdbId(response.id())
			       .mediaType(MediaType.TV)
			       .title(response.name())
			       .originalTitle(response.originalName())
			       .overview(response.overview())
			       .posterPath(response.posterPath())
			       .firstAirDate(parseDate(response.firstAirDate()))
			       .numberOfSeasons(response.numberOfSeasons())
			       .numberOfEpisodes(response.numberOfEpisodes())
			       .voteAverage(response.voteAverage())
			       .build();
	}

	public MediaShortInfo mapToShortInfo(Media media) {
		return new MediaShortInfo(
			media.getTmdbId(),
			media.getMediaType(),
			media.getTitle(),
			buildPosterUrl(media.getPosterPath()),
			media.getVoteAverage()
		);
	}

	public MediaShortInfo mapToShortInfo(SearchResult result) {
		return switch (result) {
			case TmdbMovieSearchResult r -> new MediaShortInfo(
				r.id(),
				MediaType.MOVIE,
				r.title(),
				buildPosterUrl(r.posterPath()),
				r.voteAverage()
			);

			case TmdbTvSearchResult r -> new MediaShortInfo(
				r.id(),
				MediaType.TV,
				r.name(),
				buildPosterUrl(r.posterPath()),
				r.voteAverage()
			);

			default -> throw new IllegalArgumentException("Unknown search result type" + result.getClass().getSimpleName());
		};
	}

	public String buildPosterUrl(String posterPath) {
		return posterPath == null
			       ? null
			       : imageBaseUrl + posterPath;
	}

	public LocalDate parseDate(String date) {
		return date == null || date.isBlank()
			       ? null
			       : LocalDate.parse(date);
	}
}
