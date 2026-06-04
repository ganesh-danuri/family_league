package com.divami.familyleague.domain;

import com.divami.familyleague.domain.audit.Auditable;
import com.divami.familyleague.domain.type.MatchStage;
import com.divami.familyleague.domain.type.MatchStatus;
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

/** A fixture between two season teams. {@code predictionLockAt} = start_time - 1h (D6, D10). */
@Entity
@Table(name = "match")
@Getter
@Setter
public class Match extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "season_id", nullable = false)
    private Season season;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "home_season_team_id", nullable = false)
    private SeasonTeam homeSeasonTeam;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "away_season_team_id", nullable = false)
    private SeasonTeam awaySeasonTeam;

    @Column(name = "start_time", nullable = false)
    private OffsetDateTime startTime;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venue_id", nullable = false)
    private Venue venue;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "stage", columnDefinition = "match_stage", nullable = false)
    private MatchStage stage;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "status", columnDefinition = "match_status", nullable = false)
    private MatchStatus status = MatchStatus.SCHEDULED;

    @Column(name = "prediction_lock_at", nullable = false)
    private OffsetDateTime predictionLockAt;
}
