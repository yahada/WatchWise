package com.yahada.repoitory;

import com.yahada.entity.CreditType;
import com.yahada.entity.MediaCredit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MediaCreditRepository extends JpaRepository<MediaCredit, Long> {

	List<MediaCredit> findByMediaIdOrderByCreditOrderAsc(Long mediaId);

	List<MediaCredit> findByMediaIdAndCreditTypeOrderByCreditOrderAsc(Long mediaId, CreditType creditType);

	void deleteByMediaId(Long mediaId);
}