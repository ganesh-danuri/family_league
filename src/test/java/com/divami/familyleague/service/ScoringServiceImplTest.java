package com.divami.familyleague.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyShort;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.divami.familyleague.domain.Match;
import com.divami.familyleague.domain.PredictionType;
import com.divami.familyleague.domain.Season;
import com.divami.familyleague.domain.SeasonTeam;
import com.divami.familyleague.domain.type.AnswerKind;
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
import com.divami.familyleague.web.dto.PublishMatchResultsRequest;
import com.divami.familyleague.web.dto.PublishStandingsRequest;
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

@ExtendWith(MockitoExtension.class)
class ScoringServiceImplTest {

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

    /** A match whose season is OPEN and whose prediction window has already closed (publishable). */
    private Match publishableMatch() {
        Season season = new Season();
        season.setId(UUID.randomUUID());
        season.setStatus(SeasonStatus.OPEN);
        Match match = new Match();
        match.setId(1L);
        match.setSeason(season);
        match.setPredictionLockAt(OffsetDateTime.now().minusHours(2));
        return match;
    }

    private PredictionType type(String code, AnswerKind kind) {
        PredictionType t = new PredictionType();
        t.setId(1);
        t.setCode(code);
        t.setAnswerKind(kind);
        t.setPoints((short) 1);
        return t;
    }

    // ---- publishMatchResults guards ----

    @Test
    void publishMatchResults_matchNotFound_throws() {
        when(matchRepository.findByIdAndDeletedFalse(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().publishMatchResults(99L,
                new PublishMatchResultsRequest(List.of(new MatchResultItem("WINNER", PredictedOutcome.HOME, null)))))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void publishMatchResults_closedSeason_throws() {
        Match match = publishableMatch();
        match.getSeason().setStatus(SeasonStatus.CLOSED);
        when(matchRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(match));

        assertThatThrownBy(() -> service().publishMatchResults(1L,
                new PublishMatchResultsRequest(List.of(new MatchResultItem("WINNER", PredictedOutcome.HOME, null)))))
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("closed season");
        verify(matchPredictionRepository, never()).scorePredictions(any(), any(), anyShort());
    }

    @Test
    void publishMatchResults_lockNotPassed_throws() {
        Match match = publishableMatch();
        match.setPredictionLockAt(OffsetDateTime.now().plusHours(2));
        when(matchRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(match));

        assertThatThrownBy(() -> service().publishMatchResults(1L,
                new PublishMatchResultsRequest(List.of(new MatchResultItem("WINNER", PredictedOutcome.HOME, null)))))
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("before the prediction window closes");
    }

    @Test
    void publishMatchResults_drawForNonWinnerType_throws() {
        Match match = publishableMatch();
        when(matchRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(match));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(UUID.randomUUID()));
        when(predictionTypeRepository.findByCodeAndDeletedFalse("TOSS"))
                .thenReturn(Optional.of(type("TOSS", AnswerKind.TEAM_SLOT)));

        assertThatThrownBy(() -> service().publishMatchResults(1L,
                new PublishMatchResultsRequest(List.of(new MatchResultItem("TOSS", PredictedOutcome.DRAW, null)))))
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("DRAW");
    }

    @Test
    void publishMatchResults_teamSlotTypeWithPlayerId_throws() {
        Match match = publishableMatch();
        when(matchRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(match));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(UUID.randomUUID()));
        when(predictionTypeRepository.findByCodeAndDeletedFalse("WINNER"))
                .thenReturn(Optional.of(type("WINNER", AnswerKind.TEAM_SLOT)));

        assertThatThrownBy(() -> service().publishMatchResults(1L,
                new PublishMatchResultsRequest(List.of(new MatchResultItem("WINNER", null, UUID.randomUUID())))))
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("outcome");
    }

    @Test
    void publishMatchResults_playerTypeWithoutPlayerId_throws() {
        Match match = publishableMatch();
        when(matchRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(match));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(UUID.randomUUID()));
        when(predictionTypeRepository.findByCodeAndDeletedFalse("PLAYER_OF_MATCH"))
                .thenReturn(Optional.of(type("PLAYER_OF_MATCH", AnswerKind.PLAYER)));

        assertThatThrownBy(() -> service().publishMatchResults(1L,
                new PublishMatchResultsRequest(List.of(new MatchResultItem("PLAYER_OF_MATCH", PredictedOutcome.HOME, null)))))
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("playerId");
    }

    // ---- publishStandings guards ----

    private Season openSeasonWithClosedWindow() {
        Season season = new Season();
        season.setId(UUID.randomUUID());
        season.setStatus(SeasonStatus.OPEN);
        season.setLeaguePredictionLockAt(OffsetDateTime.now().minusHours(5));
        return season;
    }

    @Test
    void publishStandings_closedSeason_throws() {
        Season season = openSeasonWithClosedWindow();
        season.setStatus(SeasonStatus.CLOSED);
        when(seasonRepository.findByIdAndDeletedFalse(season.getId())).thenReturn(Optional.of(season));

        assertThatThrownBy(() -> service().publishStandings(season.getId(),
                new PublishStandingsRequest(List.of(UUID.randomUUID()))))
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("closed season");
        verify(positionRepository, never()).scorePositions(any(), anyShort());
    }

    @Test
    void publishStandings_windowNotClosed_throws() {
        Season season = openSeasonWithClosedWindow();
        season.setLeaguePredictionLockAt(OffsetDateTime.now().plusHours(5));
        when(seasonRepository.findByIdAndDeletedFalse(season.getId())).thenReturn(Optional.of(season));

        assertThatThrownBy(() -> service().publishStandings(season.getId(),
                new PublishStandingsRequest(List.of(UUID.randomUUID()))))
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("before the league prediction window closes");
    }

    @Test
    void publishStandings_incompletePermutation_throws() {
        Season season = openSeasonWithClosedWindow();
        when(seasonRepository.findByIdAndDeletedFalse(season.getId())).thenReturn(Optional.of(season));
        // Season has two teams, but the ranking lists only one.
        UUID teamA = UUID.randomUUID();
        UUID teamB = UUID.randomUUID();
        when(seasonTeamRepository.findBySeason_IdAndDeletedFalse(season.getId()))
                .thenReturn(List.of(seasonTeam(teamA), seasonTeam(teamB)));

        assertThatThrownBy(() -> service().publishStandings(season.getId(),
                new PublishStandingsRequest(List.of(teamA))))
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("every season team exactly once");
    }

    @Test
    void publishStandings_duplicateTeam_throws() {
        Season season = openSeasonWithClosedWindow();
        when(seasonRepository.findByIdAndDeletedFalse(season.getId())).thenReturn(Optional.of(season));
        UUID teamA = UUID.randomUUID();

        assertThatThrownBy(() -> service().publishStandings(season.getId(),
                new PublishStandingsRequest(List.of(teamA, teamA))))
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("duplicate");
    }

    private SeasonTeam seasonTeam(UUID id) {
        SeasonTeam st = new SeasonTeam();
        st.setId(id);
        return st;
    }
}
