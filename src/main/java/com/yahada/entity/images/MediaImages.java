package com.yahada.entity.images;

import com.yahada.entity.enums.MediaImageType;
import com.yahada.entity.enums.MediaType;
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
@Table(name = "media_images")
public class MediaImages {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	Long id;

	@Column(name = "tmdb_id")
	Long tmdbId;

	@Enumerated(EnumType.STRING)
	@Column(name = "media_type")
	MediaType mediaType;

	@Enumerated(EnumType.STRING)
	@Column(name = "image_type")
	MediaImageType imageType;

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
