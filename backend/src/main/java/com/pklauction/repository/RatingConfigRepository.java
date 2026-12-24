package com.pklauction.repository;

import com.pklauction.domain.RatingConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface RatingConfigRepository extends JpaRepository<RatingConfig, Long> {
    Optional<RatingConfig> findByConfigName(String configName);
}

