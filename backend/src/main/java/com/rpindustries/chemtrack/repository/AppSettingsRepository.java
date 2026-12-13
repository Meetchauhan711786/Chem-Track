package com.rpindustries.chemtrack.repository;

import com.rpindustries.chemtrack.entity.AppSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppSettingsRepository extends JpaRepository<AppSettings, Long> {
}
