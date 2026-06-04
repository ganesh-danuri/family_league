package com.divami.familyleague.domain;

import com.divami.familyleague.domain.audit.Auditable;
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
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcType;
import org.hibernate.dialect.type.PostgreSQLEnumJdbcType;

/** Admin-published actual outcome for one prediction type on a match (vision 3.4). */
@Entity
@Table(name = "match_result")
@Getter
@Setter
public class MatchResult extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prediction_type_id", nullable = false)
    private PredictionType predictionType;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "correct_outcome", columnDefinition = "predicted_outcome")
    private PredictedOutcome correctOutcome;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "correct_player_id")
    private Player correctPlayer;

    @Column(name = "published_at", nullable = false)
    private OffsetDateTime publishedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "published_by", nullable = false)
    private User publishedBy;
}
