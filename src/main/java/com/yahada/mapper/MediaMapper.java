package com.yahada.mapper;

import com.yahada.dto.MediaShortInfo;
import com.yahada.dto.MovieDetailsDto;
import com.yahada.dto.TvShowDetailsDto;
import com.yahada.entity.Genre;
import com.yahada.entity.Media;
import com.yahada.entity.MediaType;
import com.yahada.net.tmdb.dto.TmdbGenre;
import com.yahada.net.tmdb.dto.responses.TmdbMovieResponse;
import com.yahada.net.tmdb.dto.responses.TmdbTvShowResponse;
import com.yahada.net.tmdb.dto.search.SearchResult;
import com.yahada.net.tmdb.dto.search.TmdbMovieSearchResult;
import com.yahada.net.tmdb.dto.search.TmdbTvSearchResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class MediaMapper {

	private final String imageBaseUrl;

	public MediaMapper(@Value("${tmdb.api.image-base-url}") String imageBaseUrl) {
		this.imageBaseUrl = imageBaseUrl;
	}

	public MovieDetailsDto mapToMovieDetailsDto(Media movieData) {
		if (movieData.getMediaType() != MediaType.MOVIE) {
			throw new IllegalArgumentException("Can't parse data of this media type to movie data");
		}

		return new MovieDetailsDto(
			movieData.getId(),
			movieData.getTitle(),
			movieData.getOriginalTitle(),
			movieData.getOverview(),
			movieData.getPosterPath(),
			movieData.getReleaseDate(),
			movieData.getRuntime(),
			movieData.getVoteAverage(),
			getGenreSet(movieData.getGenres())
		);
	}

	public TvShowDetailsDto mapToTvShowDetailsDto(Media tvShowData) {
		if (tvShowData.getMediaType() != MediaType.TV) {
			throw new IllegalArgumentException("Can't parse data of this media type to tv show data");
		}
		return new TvShowDetailsDto(
			tvShowData.getId(),
			tvShowData.getTitle(),
			tvShowData.getOriginalTitle(),
			tvShowData.getOverview(),
			tvShowData.getPosterPath(),
			tvShowData.getFirstAirDate(),
			tvShowData.getNumberOfSeasons(),
			tvShowData.getNumberOfEpisodes(),
			tvShowData.getVoteAverage(),
			getGenreSet(tvShowData.getGenres())
		);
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
			       .genres(mapToGenreSet(response.genres()))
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
			       .genres(mapToGenreSet(response.genres()))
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

	private Set<Genre> mapToGenreSet(List<TmdbGenre> tmdbGenres) {
		return tmdbGenres.stream()
			       .map(tmdbGenre -> new Genre(tmdbGenre.id(), tmdbGenre.name()))
			       .collect(Collectors.toSet());
	}


	private String buildPosterUrl(String posterPath) {
		return posterPath == null
			       ? null
			       : imageBaseUrl + posterPath;
	}

	public LocalDate parseDate(String date) {
		return date == null || date.isBlank()
			       ? null
			       : LocalDate.parse(date);
	}

	public Set<String> getGenreSet(Set<Genre> tmdbGenres) {
		return tmdbGenres.stream().map(Genre::getName).collect(Collectors.toSet());
	}
}
