package com.yahada.entity.images;

import com.yahada.entity.enums.MediaImageType;
import com.yahada.entity.enums.MediaType;
import com.yahada.entity.user.Language;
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
@Table(name = "media_images")
public class MediaImage {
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

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "language_id")
	Language language;

	@CreationTimestamp
	@Column(name = "created_at")
	LocalDateTime createdAt;
}
