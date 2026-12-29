package com.yahada.entity.images;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Builder
@Table(name = "person_images")
public class PersonImage {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "tmdb_id")
	private Long tmdbId;

	@Column(name = "path")
	private String path;

	@Column(name = "width")
	private Integer width;

	@Column(name = "height")
	private Integer height;

	@CreationTimestamp
	@Column(name = "created_at")
	private LocalDateTime createdAt;
}
