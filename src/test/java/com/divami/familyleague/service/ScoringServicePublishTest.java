package com.divami.familyleague.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyShort;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.divami.familyleague.domain.Match;
import com.divami.familyleague.domain.MatchResult;
import com.divami.familyleague.domain.Player;
import com.divami.familyleague.domain.PredictionType;
import com.divami.familyleague.domain.Season;
import com.divami.familyleague.domain.SeasonStanding;
import com.divami.familyleague.domain.SeasonTeam;
import com.divami.familyleague.domain.User;
import com.divami.familyleague.domain.type.AnswerKind;
import com.divami.familyleague.domain.type.MatchStatus;
import com.divami.familyleague.domain.type.PredictedOutcome;
import com.divami.familyleague.domain.type.SeasonStatus;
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
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.AuditorAware;

/** Happy-path coverage for the scoring publish flows (the guard branches live in ScoringServiceImplTest). */
@ExtendWith(MockitoExtension.class)
class ScoringServicePublishTest {

    @Mock MatchRepository matchRepository;
    @Mock MatchResultRepository matchResultRepository;
    @Mock MatchPredictionRepository matchPredictionRepository;
    @Mock PredictionTypeRepository predictionTypeRepository;
    @Mock PlayerRepository playerRepository;
    @Mock SeasonRepository seasonRepository;
    @Mock SeasonStandingRepository seasonStandingRepository;
    @Mock SeasonTeamRepository seasonTeamRepository;
    @Mock LeaguePredictionPositionRepository positionRepository;
    @Mock UserRepository userRepository;
    @Mock NotificationService notificationService;
    @Mock ApplicationEventPublisher eventPublisher;
    @Mock AuditorAware<UUID> auditorAware;

    private ScoringServiceImpl service() {
        return new ScoringServiceImpl(matchRepository, matchResultRepository, matchPredictionRepository,
                predictionTypeRepository, playerRepository, seasonRepository, seasonStandingRepository,
                seasonTeamRepository, positionRepository, userRepository, notificationService,
                eventPublisher, auditorAware, (short) 1);
    }

    private Match publishableMatch() {
        Season season = new Season();
        season.setId(UUID.randomUUID());
        season.setStatus(SeasonStatus.OPEN);
        Match m = new Match();
        m.setId(1L);
        m.setSeason(season);
        m.setPredictionLockAt(OffsetDateTime.now().minusHours(2)); // window closed -> publishable
        return m;
    }

    private PredictionType type(String code, AnswerKind kind) {
        PredictionType t = new PredictionType();
        t.setId(1);
        t.setCode(code);
        t.setAnswerKind(kind);
        t.setPoints((short) 1);
        return t;
    }

    private SeasonTeam seasonTeam(UUID id, String name) {
        SeasonTeam st = new SeasonTeam();
        st.setId(id);
        st.setDisplayName(name);
        return st;
    }

    @Test
    void publishMatchResults_winner_scoresAndPublishesEvent() {
        Match m = publishableMatch();
        when(matchRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(m));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(UUID.randomUUID()));
        when(predictionTypeRepository.findByCodeAndDeletedFalse("WINNER"))
                .thenReturn(Optional.of(type("WINNER", AnswerKind.TEAM_SLOT)));
        when(matchResultRepository.findByMatch_IdAndPredictionType_IdAndDeletedFalse(1L, 1))
                .thenReturn(Optional.empty());
        when(userRepository.getReferenceById(any())).thenReturn(new User());
        when(matchResultRepository.save(any(MatchResult.class))).thenAnswer(i -> i.getArgument(0));

        List<MatchResultResponse> out = service().publishMatchResults(1L,
                new PublishMatchResultsRequest(List.of(new MatchResultItem("WINNER", PredictedOutcome.HOME, null))));

        assertThat(out).hasSize(1);
        assertThat(m.getStatus()).isEqualTo(MatchStatus.PLAYED);
        verify(matchPredictionRepository).scorePredictions(1L, 1, (short) 1);
        verify(notificationService).notifyResultPublished(m);
        verify(eventPublisher).publishEvent(any(LeaderboardRecomputeRequested.class));
    }

    @Test
    void publishMatchResults_playerOfMatch_resolvesPlayer() {
        Match m = publishableMatch();
        UUID playerId = UUID.randomUUID();
        Player player = new Player();
        player.setId(playerId);
        when(matchRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(m));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(UUID.randomUUID()));
        when(predictionTypeRepository.findByCodeAndDeletedFalse("PLAYER_OF_MATCH"))
                .thenReturn(Optional.of(type("PLAYER_OF_MATCH", AnswerKind.PLAYER)));
        when(playerRepository.findByIdAndDeletedFalse(playerId)).thenReturn(Optional.of(player));
        when(matchResultRepository.findByMatch_IdAndPredictionType_IdAndDeletedFalse(1L, 1))
                .thenReturn(Optional.empty());
        when(userRepository.getReferenceById(any())).thenReturn(new User());
        when(matchResultRepository.save(any(MatchResult.class))).thenAnswer(i -> i.getArgument(0));

        List<MatchResultResponse> out = service().publishMatchResults(1L,
                new PublishMatchResultsRequest(List.of(new MatchResultItem("PLAYER_OF_MATCH", null, playerId))));

        assertThat(out).hasSize(1);
        assertThat(out.get(0).correctPlayerId()).isEqualTo(playerId);
    }

    @Test
    void publishStandings_success_scoresPositionsAndPublishesEvent() {
        Season s = new Season();
        s.setId(UUID.randomUUID());
        s.setStatus(SeasonStatus.OPEN);
        s.setLeaguePredictionLockAt(OffsetDateTime.now().minusHours(5)); // closed
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        when(seasonRepository.findByIdAndDeletedFalse(s.getId())).thenReturn(Optional.of(s));
        when(seasonTeamRepository.findBySeason_IdAndDeletedFalse(s.getId()))
                .thenReturn(List.of(seasonTeam(a, "A"), seasonTeam(b, "B")));
        when(seasonStandingRepository.findBySeason_IdAndDeletedFalseOrderByPositionAsc(s.getId()))
                .thenReturn(List.of());
        when(seasonTeamRepository.getReferenceById(a)).thenReturn(seasonTeam(a, "A"));
        when(seasonTeamRepository.getReferenceById(b)).thenReturn(seasonTeam(b, "B"));

        List<SeasonStandingResponse> out = service().publishStandings(s.getId(),
                new PublishStandingsRequest(List.of(a, b)));

        assertThat(out).hasSize(2);
        assertThat(out.get(0).position()).isEqualTo((short) 1);
        verify(positionRepository).scorePositions(eq(s.getId()), anyShort());
        verify(eventPublisher).publishEvent(any(LeaderboardRecomputeRequested.class));
    }

    @Test
    void getMatchResults_matchNotFound_throws() {
        when(matchRepository.existsByIdAndDeletedFalse(9L)).thenReturn(false);
        assertThatThrownBy(() -> service().getMatchResults(9L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getMatchResults_ok_returnsList() {
        when(matchRepository.existsByIdAndDeletedFalse(1L)).thenReturn(true);
        when(matchResultRepository.findByMatch_IdAndDeletedFalse(1L)).thenReturn(List.of());
        assertThat(service().getMatchResults(1L)).isEmpty();
    }

    @Test
    void getStandings_seasonNotFound_throws() {
        UUID seasonId = UUID.randomUUID();
        when(seasonRepository.findByIdAndDeletedFalse(seasonId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().getStandings(seasonId)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getStandings_ok_returnsList() {
        UUID seasonId = UUID.randomUUID();
        when(seasonRepository.findByIdAndDeletedFalse(seasonId)).thenReturn(Optional.of(new Season()));
        when(seasonStandingRepository.findBySeason_IdAndDeletedFalseOrderByPositionAsc(seasonId))
                .thenReturn(List.of());
        assertThat(service().getStandings(seasonId)).isEmpty();
    }
}
