package com.yahada.repoitory;

import com.yahada.entity.MediaRelation;
import com.yahada.entity.RelationType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MediaRelationRepository
	extends JpaRepository<MediaRelation, Long> {

	List<MediaRelation> findByMediaIdAndRelationTypeOrderByPositionAsc(Long mediaId, RelationType relationType);
	void deleteByMediaIdAndRelationType(Long mediaId, RelationType relationType);
}