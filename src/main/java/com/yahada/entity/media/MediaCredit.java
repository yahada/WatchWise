package com.yahada.entity.media;

import com.yahada.entity.person.Person;
import com.yahada.entity.enums.CreditType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "media_credits")
@Getter
@Setter
@NoArgsConstructor
public class MediaCredit {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "media_id", nullable = false)
	private Media media;

	@Column(name = "person_tmdb_id", nullable = false)
	private Long personTmdbId;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "person_tmdb_id", referencedColumnName = "tmdb_id", insertable = false, updatable = false)
	private Person person;

	@Column(nullable = false)
	private String name;

	@Column(name = "poster_path")
	private String posterPath;

	@Column(name = "character_name")
	private String character;

	private String job;

	@Enumerated(EnumType.STRING)
	@Column(name = "credit_type", nullable = false)
	private CreditType creditType;

	@Column(name = "credit_order")
	private Integer creditOrder;
}