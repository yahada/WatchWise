package com.yahada.entity.person;

import com.yahada.entity.enums.CreditType;
import com.yahada.entity.enums.MediaType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "person_credits")
public class PersonCredit {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "person_id", nullable = false)
	private Person person;

	@Column(name = "media_tmdb_id", nullable = false)
	private Long mediaTmdbId;

	@Enumerated(EnumType.STRING)
	@Column(name = "media_type", nullable = false, length = 10)
	private MediaType mediaType;

	@Column(nullable = false)
	private String title;

	@Column(name = "poster_path")
	private String posterPath;

	@Enumerated(EnumType.STRING)
	@Column(name = "credit_type", nullable = false, length = 10)
	private CreditType creditType;

	@Column(name = "character_name")
	private String character;

	private String job;
}
