package com.yahada.entity.media;

import com.yahada.entity.enums.MediaType;
import com.yahada.entity.enums.RelationType;
import com.yahada.entity.user.Language;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "media")
public class Media {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "tmdb_id", nullable = false)
	private Long tmdbId;

	@Enumerated(EnumType.STRING)
	@Column(name = "media_type", nullable = false, length = 10)
	@Builder.Default
	private MediaType mediaType = MediaType.MOVIE;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "language_id", nullable = false)
	private Language language;

	@Column(name = "title", nullable = false)
	private String title;

	@Column(name = "original_title")
	private String originalTitle;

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

	@Column(name = "details_fetched_at")
	private LocalDateTime detailsFetchedAt;

	@ManyToMany
	@JoinTable(
		name = "media_genres",
		joinColumns = @JoinColumn(name = "media_id"),
		inverseJoinColumns = @JoinColumn(name = "genre_id")
	)
	@Builder.Default
	private Set<Genre> genres = new HashSet<>();

	@OneToMany(mappedBy = "media", cascade = CascadeType.ALL, orphanRemoval = true)
	@Builder.Default
	private List<MediaCredit> credits = new ArrayList<>();

	@OneToMany(mappedBy = "media", cascade = CascadeType.ALL, orphanRemoval = true)
	@SQLRestriction("relation_type = 'RECOMMENDATION'")
	@Builder.Default
	private List<MediaRelation> recommendations = new ArrayList<>();

	@OneToMany(mappedBy = "media", cascade = CascadeType.ALL, orphanRemoval = true)
	@SQLRestriction("relation_type = 'SIMILAR'")
	@Builder.Default
	private List<MediaRelation> similar = new ArrayList<>();

	public void addCredit(MediaCredit credit) {
		credits.add(credit);
		credit.setMedia(this);
	}

	public void addRecommendation(MediaRelation relation) {
		relation.setRelationType(RelationType.RECOMMENDATION);
		recommendations.add(relation);
		relation.setMedia(this);
	}

	public void addSimilar(MediaRelation relation) {
		relation.setRelationType(RelationType.SIMILAR);
		similar.add(relation);
		relation.setMedia(this);
	}
}
