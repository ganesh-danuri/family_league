package com.divami.familyleague.repository;

import com.divami.familyleague.domain.MatchResult;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MatchResultRepository extends JpaRepository<MatchResult, Long> {

    Optional<MatchResult> findByMatch_IdAndPredictionType_IdAndDeletedFalse(Long matchId, Integer predictionTypeId);

    List<MatchResult> findByMatch_IdAndDeletedFalse(Long matchId);
}
