package com.divami.familyleague.repository;

import com.divami.familyleague.domain.LeaguePrediction;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeaguePredictionRepository extends JpaRepository<LeaguePrediction, UUID> {

    Optional<LeaguePrediction> findBySeason_IdAndUser_IdAndDeletedFalse(UUID seasonId, UUID userId);

    Page<LeaguePrediction> findBySeason_IdAndDeletedFalse(UUID seasonId, Pageable pageable);
}
