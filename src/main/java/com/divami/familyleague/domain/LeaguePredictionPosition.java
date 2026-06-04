package com.divami.familyleague.domain;

import com.divami.familyleague.domain.audit.BaseAudit;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** One predicted slot of a league leaderboard. Slim audit; scored per-position (D8, D12). */
@Entity
@Table(name = "league_prediction_position")
@Getter
@Setter
public class LeaguePredictionPosition extends BaseAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "league_prediction_id", nullable = false)
    private LeaguePrediction leaguePrediction;

    @Column(name = "position", nullable = false)
    private Short position;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "season_team_id", nullable = false)
    private SeasonTeam seasonTeam;

    @Column(name = "is_correct")
    private Boolean isCorrect;

    @Column(name = "points_awarded", nullable = false)
    private Short pointsAwarded = 0;
}
