package com.yahada.mapper.media;

import com.yahada.dto.media.MediaCreditDto;
import com.yahada.dto.media.MediaShortInfoDto;
import com.yahada.dto.media.MovieDetailsDto;
import com.yahada.dto.media.TvShowDetailsDto;
import com.yahada.entity.enums.CreditType;
import com.yahada.entity.enums.MediaType;
import com.yahada.entity.enums.RelationType;
import com.yahada.entity.media.Genre;
import com.yahada.entity.media.Media;
import com.yahada.entity.media.MediaCredit;
import com.yahada.entity.media.MediaRelation;
import com.yahada.entity.person.Person;
import com.yahada.integration.tmdb.dto.media.TmdbGenre;
import com.yahada.integration.tmdb.dto.media.TmdbMediaCreditItem;
import com.yahada.integration.tmdb.dto.media.TmdbMediaCredits;
import com.yahada.integration.tmdb.dto.media.TmdbMovieResponse;
import com.yahada.integration.tmdb.dto.media.TmdbRecommendationItem;
import com.yahada.integration.tmdb.dto.media.TmdbRecommendationsResponse;
import com.yahada.integration.tmdb.dto.media.TmdbTvShowResponse;
import com.yahada.integration.tmdb.dto.search.SearchResult;
import com.yahada.integration.tmdb.dto.search.TmdbMovieSearchResult;
import com.yahada.integration.tmdb.dto.search.TmdbTvSearchResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class MediaMapper {

	private final String imageBaseUrl;

	public MediaMapper(@Value("${tmdb.api.image-base-url}") String imageBaseUrl) {
		this.imageBaseUrl = imageBaseUrl;
	}

	public MovieDetailsDto mapToMovieDetailsDto(Media media) {
		return new MovieDetailsDto(
			media.getTmdbId(),
			media.getTitle(),
			media.getOriginalTitle(),
			media.getOverview(),
			buildPosterUrl(media.getPosterPath()),
			media.getReleaseDate(),
			media.getRuntime(),
			media.getVoteAverage(),
			getGenreSet(media.getGenres()),
			mapCredits(media, CreditType.CAST),
			mapCredits(media, CreditType.CREW),
			mapRelations(media.getRecommendations()),
			mapRelations(media.getSimilar())
		);
	}

	public TvShowDetailsDto mapToTvShowDetailsDto(Media media) {
		return new TvShowDetailsDto(
			media.getTmdbId(),
			media.getTitle(),
			media.getOriginalTitle(),
			media.getOverview(),
			buildPosterUrl(media.getPosterPath()),
			media.getFirstAirDate(),
			media.getNumberOfSeasons(),
			media.getNumberOfEpisodes(),
			media.getVoteAverage(),
			getGenreSet(media.getGenres()),
			mapCredits(media, CreditType.CAST),
			mapCredits(media, CreditType.CREW),
			mapRelations(media.getRecommendations()),
			mapRelations(media.getSimilar())
		);
	}

	private List<MediaCreditDto> mapCredits(Media media, CreditType creditType) {
		return media
			       .getCredits()
			       .stream()
			       .filter(credit -> credit.getCreditType() == creditType)
			       .map(this::mapToCreditDto)
			       .toList();
	}

	private List<MediaShortInfoDto> mapRelations(List<MediaRelation> relations) {
		return relations
			       .stream()
			       .sorted(Comparator.comparing(MediaRelation::getPosition))
			       .map(this::mapToShortInfo)
			       .toList();
	}

	public Media mapToMedia(TmdbMovieResponse response) {
		Media media = Media.builder()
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

		mapToCredits(response.credits()).forEach(media::addCredit);
		mapToRelations(response.recommendations(), RelationType.RECOMMENDATION, MediaType.MOVIE)
			.forEach(media::addRecommendation);
		mapToRelations(response.similar(), RelationType.SIMILAR, MediaType.MOVIE)
			.forEach(media::addSimilar);
		return media;
	}

	public Media mapToMedia(TmdbTvShowResponse response) {
		Media media = Media.builder()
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

		mapToCredits(response.credits()).forEach(media::addCredit);
		mapToRelations(response.recommendations(), RelationType.RECOMMENDATION, MediaType.TV)
			.forEach(media::addRecommendation);
		mapToRelations(response.similar(), RelationType.SIMILAR, MediaType.TV)
			.forEach(media::addSimilar);
		return media;
	}

	public MediaShortInfoDto mapToShortInfo(Media media) {
		return new MediaShortInfoDto(
			media.getTmdbId(),
			media.getMediaType(),
			media.getTitle(),
			buildPosterUrl(media.getPosterPath()),
			media.getVoteAverage()
		);
	}

	public MediaShortInfoDto mapToShortInfo(SearchResult result) {
		return switch (result) {
			case TmdbMovieSearchResult r -> new MediaShortInfoDto(
				r.id(),
				MediaType.MOVIE,
				r.title(),
				buildPosterUrl(r.posterPath()),
				r.voteAverage()
			);

			case TmdbTvSearchResult r -> new MediaShortInfoDto(
				r.id(),
				MediaType.TV,
				r.name(),
				buildPosterUrl(r.posterPath()),
				r.voteAverage()
			);

			default -> throw new IllegalArgumentException(
				"Unknown search result type" + result.getClass().getSimpleName()
			);
		};
	}

	private Set<Genre> mapToGenreSet(List<TmdbGenre> tmdbGenres) {
		if (tmdbGenres == null) {
			return Set.of();
		}

		return tmdbGenres
			       .stream()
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
		if (tmdbGenres == null) {
			return Set.of();
		}

		return tmdbGenres
			       .stream()
			       .map(Genre::getName)
			       .collect(Collectors.toSet());
	}

	public List<MediaCredit> mapToCredits(TmdbMediaCredits credits) {
		if (credits == null) {
			return List.of();
		}

		List<MediaCredit> result = new ArrayList<>();
		result.addAll(getCredits(credits.cast(), CreditType.CAST));
		result.addAll(getCredits(credits.crew(), CreditType.CREW));
		return result;
	}

	private List<MediaCredit> getCredits(List<TmdbMediaCreditItem> items, CreditType creditType) {
		if (items == null) {
			return new ArrayList<>();
		}

		List<MediaCredit> result = new ArrayList<>();
		for (int i = 0; i < items.size(); i++) {
			TmdbMediaCreditItem item = items.get(i);
			String personName = item == null ? null : item.getDisplayName();
			if (item == null || item.id() == null || personName == null || personName.isBlank()) {
				continue;
			}

			MediaCredit credit = new MediaCredit();
			credit.setPerson(Person.builder()
				                 .tmdbId(item.id())
				                 .name(personName)
				                 .profilePath(item.profilePath())
				                 .build());
			credit.setCreditType(creditType);
			credit.setCreditOrder(i);

			if (creditType == CreditType.CAST) {
				credit.setCharacter(item.character());
			} else {
				credit.setJob(item.job());
			}

			result.add(credit);
		}
		return result;
	}

	public List<MediaRelation> mapToRelations(TmdbRecommendationsResponse response,
	                                          RelationType relationType,
	                                          MediaType mediaType) {
		if (response == null || response.results() == null) {
			return List.of();
		}

		List<MediaRelation> result = new ArrayList<>();

		for (int i = 0; i < response.results().size(); i++) {
			TmdbRecommendationItem item = response.results().get(i);

			MediaRelation relation = new MediaRelation();
			relation.setRelatedTmdbId(item.id());
			relation.setRelatedMediaType(mapRelatedMediaType(item.mediaType(), mediaType));
			relation.setTitle(item.getDisplayName());
			relation.setPosterPath(item.posterPath());
			relation.setVoteAverage(item.voteAverage());
			relation.setRelationType(relationType);
			relation.setPosition(i);

			result.add(relation);
		}

		return result;
	}

	private MediaType mapRelatedMediaType(String tmdbMediaType, MediaType fallback) {
		if (tmdbMediaType == null || tmdbMediaType.isBlank()) {
			return fallback;
		}

		return switch (tmdbMediaType.trim().toLowerCase(Locale.ROOT)) {
			case "movie" -> MediaType.MOVIE;
			case "tv" -> MediaType.TV;
			default -> fallback;
		};
	}

	public MediaCreditDto mapToCreditDto(MediaCredit credit) {
		Person person = credit.getPerson();
		return new MediaCreditDto(
			person.getTmdbId(),
			person.getName(),
			buildPosterUrl(person.getProfilePath()),
			credit.getCharacter(),
			credit.getJob(),
			credit.getCreditType()
		);
	}

	public MediaShortInfoDto mapToShortInfo(MediaRelation relation) {
		return new MediaShortInfoDto(
			relation.getRelatedTmdbId(),
			relation.getRelatedMediaType(),
			relation.getTitle(),
			buildPosterUrl(relation.getPosterPath()),
			relation.getVoteAverage()
		);
	}
}
