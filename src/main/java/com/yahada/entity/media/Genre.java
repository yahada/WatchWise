package com.yahada.entity.media;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Entity
@NoArgsConstructor
@Table(name = "genres")
public class Genre {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "tmdb_id", nullable = false, unique = true)
	private Long tmdbId;

	@Column(name = "name", length = 100, nullable = false)
	private String name;

	public Genre(Long tmdbId, String name) {
		this.tmdbId = tmdbId;
		this.name = name;
	}
}
