package com.divami.familyleague.service;

import com.divami.familyleague.domain.Match;
import com.divami.familyleague.domain.MatchResult;
import com.divami.familyleague.domain.Player;
import com.divami.familyleague.domain.PredictionType;
import com.divami.familyleague.domain.Season;
import com.divami.familyleague.domain.SeasonStanding;
import com.divami.familyleague.domain.SeasonTeam;
import com.divami.familyleague.domain.type.AnswerKind;
import com.divami.familyleague.domain.type.MatchStatus;
import com.divami.familyleague.domain.type.PredictedOutcome;
import com.divami.familyleague.domain.type.SeasonStatus;
import com.divami.familyleague.exception.InvalidStateException;
import com.divami.familyleague.exception.ResourceNotFoundException;
import com.divami.familyleague.repository.LeaguePredictionPositionRepository;
import com.divami.familyleague.repository.MatchPredictionRepository;
import com.divami.familyleague.repository.MatchRepository;
import com.divami.familyleague.repository.MatchResultRepository;
import com.divami.familyleague.repository.PlayerRepository;
import com.divami.familyleague.repository.PredictionTypeRepository;
import com.divami.familyleague.repository.SeasonRepository;
import com.divami.familyleague.repository.SeasonStandingRepository;
import com.divami.familyleague.repository.SeasonTeamRepository;
import com.divami.familyleague.repository.UserRepository;
import com.divami.familyleague.web.dto.MatchResultItem;
import com.divami.familyleague.web.dto.MatchResultResponse;
import com.divami.familyleague.web.dto.PublishMatchResultsRequest;
import com.divami.familyleague.web.dto.PublishStandingsRequest;
import com.divami.familyleague.web.dto.SeasonStandingResponse;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.AuditorAware;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScoringServiceImpl implements ScoringService {

    private static final String WINNER_CODE = "WINNER";

    private final MatchRepository matchRepository;
    private final MatchResultRepository matchResultRepository;
    private final MatchPredictionRepository matchPredictionRepository;
    private final PredictionTypeRepository predictionTypeRepository;
    private final PlayerRepository playerRepository;
    private final SeasonRepository seasonRepository;
    private final SeasonStandingRepository seasonStandingRepository;
    private final SeasonTeamRepository seasonTeamRepository;
    private final LeaguePredictionPositionRepository positionRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final ApplicationEventPublisher eventPublisher;
    private final AuditorAware<UUID> auditorAware;
    private final short leaguePositionPoints;

    public ScoringServiceImpl(MatchRepository matchRepository,
                              MatchResultRepository matchResultRepository,
                              MatchPredictionRepository matchPredictionRepository,
                              PredictionTypeRepository predictionTypeRepository,
                              PlayerRepository playerRepository,
                              SeasonRepository seasonRepository,
                              SeasonStandingRepository seasonStandingRepository,
                              SeasonTeamRepository seasonTeamRepository,
                              LeaguePredictionPositionRepository positionRepository,
                              UserRepository userRepository, NotificationService notificationService,
                              ApplicationEventPublisher eventPublisher,
                              AuditorAware<UUID> auditorAware,
                              @Value("${scoring.league-position-points:1}") short leaguePositionPoints) {
        this.matchRepository = matchRepository;
        this.matchResultRepository = matchResultRepository;
        this.matchPredictionRepository = matchPredictionRepository;
        this.predictionTypeRepository = predictionTypeRepository;
        this.playerRepository = playerRepository;
        this.seasonRepository = seasonRepository;
        this.seasonStandingRepository = seasonStandingRepository;
        this.seasonTeamRepository = seasonTeamRepository;
        this.positionRepository = positionRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.eventPublisher = eventPublisher;
        this.auditorAware = auditorAware;
        this.leaguePositionPoints = leaguePositionPoints;
    }

    @Override
    @Transactional
    public List<MatchResultResponse> publishMatchResults(Long matchId, PublishMatchResultsRequest request) {
        Match match = matchRepository.findByIdAndDeletedFalse(matchId)
                .orElseThrow(() -> new ResourceNotFoundException("Match not found: " + matchId));
        if (match.getSeason().getStatus() == SeasonStatus.CLOSED) {
            throw new InvalidStateException("A closed season is immutable; results cannot be amended (vision 3.5)");
        }
        if (match.getPredictionLockAt().isAfter(OffsetDateTime.now())) {
            throw new InvalidStateException("Cannot publish results before the prediction window closes");
        }

        UUID userId = currentUserId();
        List<MatchResultResponse> published = new ArrayList<>();
        for (MatchResultItem item : request.results()) {
            PredictionType type = predictionTypeRepository.findByCodeAndDeletedFalse(item.predictionTypeCode())
                    .orElseThrow(() -> new ResourceNotFoundException("Unknown prediction type: " + item.predictionTypeCode()));
            Player player = validateAndResolve(type, item);

            MatchResult result = matchResultRepository
                    .findByMatch_IdAndPredictionType_IdAndDeletedFalse(matchId, type.getId())
                    .orElseGet(() -> {
                        MatchResult r = new MatchResult();
                        r.setMatch(match);
                        r.setPredictionType(type);
                        return r;
                    });
            if (type.getAnswerKind() == AnswerKind.TEAM_SLOT) {
                result.setCorrectOutcome(item.outcome());
                result.setCorrectPlayer(null);
            } else {
                result.setCorrectPlayer(player);
                result.setCorrectOutcome(null);
            }
            result.setPublishedAt(OffsetDateTime.now());
            result.setPublishedBy(userRepository.getReferenceById(userId));
            result = matchResultRepository.save(result);

            // Set-based scoring for this type (flushes the result row first, then UPDATEs all predictions).
            matchPredictionRepository.scorePredictions(matchId, type.getId(), type.getPoints());
            published.add(MatchResultResponse.from(result));
        }

        match.setStatus(MatchStatus.PLAYED);
        matchRepository.save(match);
        // Alert admins of the result now (vision 28). The leaderboard recompute + "ready" email run
        // async after this transaction commits (vision 26) — see LeaderboardRecomputeListener.
        notificationService.notifyResultPublished(match);
        eventPublisher.publishEvent(new LeaderboardRecomputeRequested(match.getSeason().getId()));
        return published;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MatchResultResponse> getMatchResults(Long matchId) {
        if (!matchRepository.existsByIdAndDeletedFalse(matchId)) {
            throw new ResourceNotFoundException("Match not found: " + matchId);
        }
        return matchResultRepository.findByMatch_IdAndDeletedFalse(matchId).stream()
                .map(MatchResultResponse::from).toList();
    }

    @Override
    @Transactional
    public List<SeasonStandingResponse> publishStandings(UUID seasonId, PublishStandingsRequest request) {
        Season season = seasonRepository.findByIdAndDeletedFalse(seasonId)
                .orElseThrow(() -> new ResourceNotFoundException("Season not found: " + seasonId));
        if (season.getStatus() == SeasonStatus.CLOSED) {
            throw new InvalidStateException("A closed season is immutable; standings cannot be amended (vision 3.5)");
        }
        OffsetDateTime lockAt = season.getLeaguePredictionLockAt();
        if (lockAt == null || lockAt.isAfter(OffsetDateTime.now())) {
            throw new InvalidStateException("Cannot publish standings before the league prediction window closes");
        }

        List<UUID> ranked = request.rankedSeasonTeamIds();
        validateRankingIsCompletePermutation(seasonId, ranked);

        // Replace: soft-delete current standings, flush so the partial-unique (season_id, position)
        // frees up before reinserting (same pattern as league predictions).
        List<SeasonStanding> existing = seasonStandingRepository.findBySeason_IdAndDeletedFalseOrderByPositionAsc(seasonId);
        existing.forEach(s -> s.setDeleted(true));
        seasonStandingRepository.saveAll(existing);
        seasonStandingRepository.flush();

        List<SeasonStanding> fresh = new ArrayList<>();
        for (int i = 0; i < ranked.size(); i++) {
            SeasonStanding s = new SeasonStanding();
            s.setSeason(season);
            s.setPosition((short) (i + 1));
            s.setSeasonTeam(seasonTeamRepository.getReferenceById(ranked.get(i)));
            fresh.add(s);
        }
        seasonStandingRepository.saveAll(fresh);

        // Set-based league scoring (flushes the standing rows first). The leaderboard recompute +
        // "ready" email run async after commit (vision 26) — see LeaderboardRecomputeListener.
        positionRepository.scorePositions(seasonId, leaguePositionPoints);
        eventPublisher.publishEvent(new LeaderboardRecomputeRequested(seasonId));
        return fresh.stream().map(SeasonStandingResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SeasonStandingResponse> getStandings(UUID seasonId) {
        if (!seasonRepository.findByIdAndDeletedFalse(seasonId).isPresent()) {
            throw new ResourceNotFoundException("Season not found: " + seasonId);
        }
        return seasonStandingRepository.findBySeason_IdAndDeletedFalseOrderByPositionAsc(seasonId).stream()
                .map(SeasonStandingResponse::from).toList();
    }

    /** Validates the published answer against the type's answer_kind and returns the resolved player. */
    private Player validateAndResolve(PredictionType type, MatchResultItem item) {
        if (type.getAnswerKind() == AnswerKind.TEAM_SLOT) {
            if (item.outcome() == null || item.playerId() != null) {
                throw new InvalidStateException("This result expects an outcome (HOME/AWAY/DRAW)");
            }
            if (item.outcome() == PredictedOutcome.DRAW && !WINNER_CODE.equals(type.getCode())) {
                throw new InvalidStateException("Only the match winner may be a DRAW");
            }
            return null;
        }
        if (item.playerId() == null || item.outcome() != null) {
            throw new InvalidStateException("This result expects a playerId");
        }
        return playerRepository.findByIdAndDeletedFalse(item.playerId())
                .orElseThrow(() -> new ResourceNotFoundException("Player not found: " + item.playerId()));
    }

    private void validateRankingIsCompletePermutation(UUID seasonId, List<UUID> ranked) {
        Set<UUID> rankedSet = new HashSet<>(ranked);
        if (rankedSet.size() != ranked.size()) {
            throw new InvalidStateException("Standings contain a duplicate team");
        }
        Set<UUID> seasonTeamIds = seasonTeamRepository.findBySeason_IdAndDeletedFalse(seasonId).stream()
                .map(SeasonTeam::getId).collect(Collectors.toSet());
        if (!rankedSet.equals(seasonTeamIds)) {
            throw new InvalidStateException("Standings must include every season team exactly once");
        }
    }

    private UUID currentUserId() {
        return auditorAware.getCurrentAuditor()
                .orElseThrow(() -> new IllegalStateException("No authenticated user"));
    }
}
