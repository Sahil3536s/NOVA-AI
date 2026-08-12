package com.nova.backend.settings;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA Repository for UserSettings.
 */
@Repository
public interface UserSettingsRepository extends JpaRepository<UserSettings, Long> {
}
