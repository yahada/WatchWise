package com.yahada.mapper;

import com.yahada.dto.PersonCreditDto;
import com.yahada.dto.PersonDto;
import com.yahada.dto.PersonShortInfoDto;
import com.yahada.entity.MediaCredit;
import com.yahada.entity.Person;
import com.yahada.net.tmdb.dto.responses.TmdbPersonResponse;
import com.yahada.net.tmdb.dto.search.TmdbPersonSearchResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
public class PersonMapper {
	private final String imageBaseUrl;

	public PersonMapper(@Value("${tmdb.api.image-base-url}") String imageBaseUrl) {
		this.imageBaseUrl = imageBaseUrl;
	}

	public Person mapToPerson(TmdbPersonResponse response) {
		return Person.builder()
			.tmdbId(response.id())
			.name(response.name())
			.birthday(parseDate(response.birthday()))
			.deathday(parseDate(response.deathday()))
			.placeOfBirth(response.placeOfBirth())
			.biography(response.biography())
			.profilePath(response.profilePath())
			.build();
	}

	public Person mapToPerson(MediaCredit credit) {
		return Person.builder()
			.tmdbId(credit.getPersonTmdbId())
			.name(credit.getName())
			.profilePath(credit.getPosterPath())
			.build();
	}

	public PersonDto mapToPersonDto(Person person) {
		return new PersonDto(
			person.getTmdbId(),
			person.getName(),
			person.getBirthday(),
			person.getDeathday(),
			person.getPlaceOfBirth(),
			person.getBiography(),
			buildImageUrl(person.getProfilePath()),
			mapCredits(person.getPersonAsCast()),
			mapCredits(person.getPersonAsCrew())
		);
	}

	public PersonShortInfoDto mapToShortInfo(Person person) {
		return new PersonShortInfoDto(
			person.getTmdbId(),
			person.getName(),
			buildImageUrl(person.getProfilePath())
		);
	}

	public PersonShortInfoDto mapToShortInfo(TmdbPersonSearchResult result) {
		return new PersonShortInfoDto(
			result.id(),
			result.name(),
			buildImageUrl(result.profilePath())
		);
	}

	private List<PersonCreditDto> mapCredits(List<MediaCredit> credits) {
		return credits.stream()
			.map(this::mapCredit)
			.toList();
	}

	private PersonCreditDto mapCredit(MediaCredit credit) {
		var media = credit.getMedia();
		return new PersonCreditDto(
			media.getTmdbId(),
			media.getMediaType(),
			media.getTitle(),
			buildImageUrl(media.getPosterPath()),
			credit.getCharacter(),
			credit.getJob()
		);
	}

	private String buildImageUrl(String path) {
		return path == null ? null : imageBaseUrl + path;
	}

	private LocalDate parseDate(String date) {
		return date == null || date.isBlank() ? null : LocalDate.parse(date);
	}
}
