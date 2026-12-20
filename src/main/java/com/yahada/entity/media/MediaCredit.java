package com.yahada.entity.media;

import com.yahada.entity.enums.CreditType;
import com.yahada.entity.person.Person;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "media_credits")
public class MediaCredit {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "media_id", nullable = false)
	private Media media;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "person_id", nullable = false)
	private Person person;

	@Column(name = "character_name")
	private String character;

	private String job;

	@Enumerated(EnumType.STRING)
	@Column(name = "credit_type", nullable = false)
	private CreditType creditType;

	@Column(name = "credit_order")
	private Integer creditOrder;
}