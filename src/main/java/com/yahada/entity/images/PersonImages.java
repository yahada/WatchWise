package com.yahada.entity.images;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "person_images")
public class PersonImages {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	Long id;

	@Column(name = "tmdb_id")
	Long tmdbId;

	@Column(name = "path")
	String path;

	@Column(name = "width")
	Integer width;

	@Column(name = "height")
	Integer height;

	@CreationTimestamp
	@Column(name = "created_at")
	LocalDateTime createdAt;
}
