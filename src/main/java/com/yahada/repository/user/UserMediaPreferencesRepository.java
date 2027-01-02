package com.yahada.repository.user;

import com.yahada.entity.enums.MediaType;
import com.yahada.entity.enums.Preference;
import com.yahada.entity.user.UserMediaPreference;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserMediaPreferencesRepository extends JpaRepository<UserMediaPreference, Long> {
	List<UserMediaPreference> findAllByUserIdAndPreference(Long userId, Preference preference);

	Optional<UserMediaPreference> findByUserIdAndMediaTypeAndTmdbId(Long userId, MediaType mediaType, Long tmdbId);

	Optional<UserMediaPreference> findByUserIdAndMediaTypeAndTmdbIdAndPreference(
		Long userId, MediaType mediaType, Long tmdbId, Preference preference);
}
