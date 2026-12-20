package com.yahada.entity.person;

import com.yahada.entity.user.Language;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "persons")
public class Person {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "tmdb_id", nullable = false)
	private Long tmdbId;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "language_id", nullable = false)
	private Language language;

	@Column(name = "name", nullable = false)
	private String name;

	@Column(name = "birthday")
	private LocalDate birthday;

	@Column(name = "deathday")
	private LocalDate deathday;

	@Column(name = "place_of_birth")
	private String placeOfBirth;

	@Column(name = "biography", columnDefinition = "TEXT")
	private String biography;

	@Column(name = "profile_path")
	private String profilePath;

	@OneToMany(mappedBy = "person", cascade = CascadeType.ALL, orphanRemoval = true)
	@Builder.Default
	private List<PersonCredit> credits = new ArrayList<>();

	@Column(name = "details_fetched_at")
	private LocalDateTime detailsFetchedAt;

	public void addCredits(List<PersonCredit> newCredits) {
		for (PersonCredit credit : newCredits) {
			credit.setPerson(this);
			credits.add(credit);
		}
	}
}
