package com.yahada.entity.user;

import com.yahada.entity.enums.MediaType;
import com.yahada.entity.enums.Preference;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "user_media_preferences")
public class UserMediaPreference {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "user_id")
	private Long userId;

	@Enumerated(EnumType.STRING)
	@Column(name = "media_type")
	private MediaType mediaType;

	@Column(name = "tmdb_id")
	private Long tmdbId;

	@Enumerated(EnumType.STRING)
	@Column(name = "preference")
	private Preference preference;
}
