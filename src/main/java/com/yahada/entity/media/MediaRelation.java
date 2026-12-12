package com.yahada.entity.media;

import com.yahada.entity.enums.MediaType;
import com.yahada.entity.enums.RelationType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "media_relations")
@Getter
@Setter
@NoArgsConstructor
public class MediaRelation {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "media_id", nullable = false)
	private Media media;

	@Column(name = "related_tmdb_id", nullable = false)
	private Long relatedTmdbId;

	@Enumerated(EnumType.STRING)
	@Column(name = "related_media_type", nullable = false)
	private MediaType relatedMediaType;

	@Column(nullable = false)
	private String title;

	@Column(name = "poster_path")
	private String posterPath;

	@Column(name = "vote_average")
	private Double voteAverage;

	@Enumerated(EnumType.STRING)
	@Column(name = "relation_type", nullable = false)
	private RelationType relationType;

	@Column(nullable = false)
	private Integer position;
}