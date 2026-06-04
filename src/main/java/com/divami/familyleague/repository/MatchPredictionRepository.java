package com.divami.familyleague.repository;

import com.divami.familyleague.domain.MatchPrediction;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MatchPredictionRepository extends JpaRepository<MatchPrediction, Long> {

    Optional<MatchPrediction> findByMatch_IdAndUser_IdAndPredictionType_IdAndDeletedFalse(
            Long matchId, UUID userId, Integer predictionTypeId);

    List<MatchPrediction> findByMatch_IdAndUser_IdAndDeletedFalse(Long matchId, UUID userId);

    Page<MatchPrediction> findByMatch_IdAndDeletedFalse(Long matchId, Pageable pageable);

    /**
     * Set-based scoring (D12): one UPDATE over every prediction of one type on one match, scored
     * against the published result. Touches only is_correct/points_awarded, so the DB lock trigger
     * (which guards predicted_outcome/answer_player_id) allows it. :points = prediction_type.points.
     */
    @Modifying(flushAutomatically = true)
    @Query(value = """
            UPDATE match_prediction mp
            SET is_correct = (
                    (mr.correct_outcome   IS NOT NULL AND mp.predicted_outcome = mr.correct_outcome)
                 OR (mr.correct_player_id IS NOT NULL AND mp.answer_player_id  = mr.correct_player_id)),
                points_awarded = CASE WHEN
                    (mr.correct_outcome   IS NOT NULL AND mp.predicted_outcome = mr.correct_outcome)
                 OR (mr.correct_player_id IS NOT NULL AND mp.answer_player_id  = mr.correct_player_id)
                  THEN :points ELSE 0 END
            FROM match_result mr
            WHERE mr.match_id = :matchId AND mr.prediction_type_id = :typeId AND mr.deleted = false
              AND mp.match_id = :matchId AND mp.prediction_type_id = :typeId AND mp.deleted = false
            """, nativeQuery = true)
    int scorePredictions(@Param("matchId") Long matchId, @Param("typeId") Integer typeId,
                         @Param("points") short points);
}
