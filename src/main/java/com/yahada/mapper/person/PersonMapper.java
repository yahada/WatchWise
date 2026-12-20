package com.yahada.mapper.person;

import com.yahada.dto.person.PersonCreditDto;
import com.yahada.dto.person.PersonDto;
import com.yahada.dto.person.PersonShortInfoDto;
import com.yahada.entity.enums.CreditType;
import com.yahada.entity.enums.MediaType;
import com.yahada.entity.media.Media;
import com.yahada.entity.person.Person;
import com.yahada.entity.person.PersonCredit;
import com.yahada.integration.tmdb.dto.person.TmdbPersonCreditDto;
import com.yahada.integration.tmdb.dto.person.TmdbPersonCredits;
import com.yahada.integration.tmdb.dto.person.TmdbPersonResponse;
import com.yahada.integration.tmdb.dto.search.TmdbPersonSearchResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Component
public class PersonMapper {
	private final String imageBaseUrl;

	public PersonMapper(@Value("${tmdb.api.image-base-url}") String imageBaseUrl) {
		this.imageBaseUrl = imageBaseUrl;
	}

	public Person mapToPerson(TmdbPersonResponse response) {
		Person person = new Person();
		person.setTmdbId(response.id());
		updatePerson(person, response);
		return person;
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
			mapCredits(person, CreditType.CAST),
			mapCredits(person, CreditType.CREW)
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

	private List<PersonCreditDto> mapCredits(Person person, CreditType type) {
		return person.getCredits().stream()
			       .filter(credit -> credit.getCreditType() == type)
			       .map(this::mapCredit)
			       .toList();
	}

	private PersonCreditDto mapCredit(PersonCredit credit) {
		Media media = credit.getMedia();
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

	public void updatePerson(Person person, TmdbPersonResponse response) {
		person.setName(response.name());
		if (response.profilePath() != null) {
			person.setProfilePath(response.profilePath());
		}

		person.setBirthday(parseDate(response.birthday()));
		person.setDeathday(parseDate(response.deathday()));
		person.setPlaceOfBirth(response.placeOfBirth());
		person.setBiography(response.biography());
	}

	public List<PersonCredit> mapToCredits(TmdbPersonResponse response) {
		List<PersonCredit> credits = new ArrayList<>();
		addCredits(credits, response.movieCredits(), MediaType.MOVIE);
		addCredits(credits, response.tvCredits(), MediaType.TV);
		return credits;
	}

	private void addCredits(List<PersonCredit> result, TmdbPersonCredits credits, MediaType mediaType) {
		if (credits == null) {
			return;
		}
		addCredits(result, credits.cast(), mediaType, CreditType.CAST);
		addCredits(result, credits.crew(), mediaType, CreditType.CREW);
	}

	private void addCredits(List<PersonCredit> result, List<TmdbPersonCreditDto> items,
	                        MediaType mediaType, CreditType creditType) {
		if (items == null) {
			return;
		}

		for (TmdbPersonCreditDto item : items) {
			if (item == null || item.id() == null) {
				continue;
			}
			String title = item.displayTitle();
			if (title == null || title.isBlank()) {
				continue;
			}

			PersonCredit credit = new PersonCredit();
			credit.setMedia(Media.builder()
				                .tmdbId(item.id())
				                .mediaType(mediaType)
				                .title(title)
				                .posterPath(item.posterPath())
				                .build());
			credit.setCreditType(creditType);
			if (creditType == CreditType.CAST) {
				credit.setCharacter(item.character());
			} else {
				credit.setJob(item.job());
			}
			result.add(credit);
		}
	}
}
