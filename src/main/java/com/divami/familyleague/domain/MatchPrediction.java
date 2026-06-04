package com.divami.familyleague.domain;

import com.divami.familyleague.domain.audit.BaseAudit;
import com.divami.familyleague.domain.type.PredictedOutcome;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcType;
import org.hibernate.dialect.type.PostgreSQLEnumJdbcType;

/**
 * A user's guess for one prediction type on one match (the giant table). Slim audit (R2).
 * Exclusive arc: exactly one of predictedOutcome / answerPlayer is set (R1); is_correct and
 * points_awarded are filled by the set-based scoring update at publish (D12).
 */
@Entity
@Table(name = "match_prediction")
@Getter
@Setter
public class MatchPrediction extends BaseAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "season_id", nullable = false)
    private Season season;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prediction_type_id", nullable = false)
    private PredictionType predictionType;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "predicted_outcome", columnDefinition = "predicted_outcome")
    private PredictedOutcome predictedOutcome;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "answer_player_id")
    private Player answerPlayer;

    @Column(name = "is_correct")
    private Boolean isCorrect;

    @Column(name = "points_awarded", nullable = false)
    private Short pointsAwarded = 0;
}
