package com.yahada.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Getter
@Setter
@Entity
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "media")
public class Media {
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name = "id")
	private UUID id;

	@Column(name = "tmdb_id", nullable = false, unique = true)
	private Integer tmdbId;

	@Enumerated(EnumType.STRING)
	@Column(name = "media_type", nullable = false, length = 10)
	private MediaType mediaType = MediaType.MOVIE;

	@Column(name = "title", nullable = false)
	private String title;

	@Column(name = "origin_title")
	private String originTitle;

	@Column(name = "overview", columnDefinition = "TEXT")
	private String overview;

	@Column(name = "poster_path")
	private String posterPath;

	@Column(name = "vote_average")
	private Double voteAverage;

	@Column(name = "runtime")
	private Integer runtime;

	@Column(name = "release_date")
	private LocalDate releaseDate;

	@Column(name = "number_of_seasons")
	private Integer numberOfSeasons;

	@Column(name = "number_of_episodes")
	private Integer numberOfEpisodes;

	@Column(name = "first_air_date")
	private LocalDate firstAirDate;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	@ManyToMany(cascade = {CascadeType.DETACH, CascadeType.MERGE, CascadeType.PERSIST, CascadeType.REFRESH}, fetch = FetchType.LAZY)
	@JoinTable(
		name = "media_genres",
		joinColumns = @JoinColumn(name = "media_id"),
		inverseJoinColumns = @JoinColumn(name = "genre_id")
	)
	private Set<Genre> genres = new HashSet<>();

	public void addGenre(Genre... newGenres) {
		Collections.addAll(genres, newGenres);
	}
}
