package com.divami.familyleague.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.divami.familyleague.domain.Match;
import com.divami.familyleague.domain.MatchPrediction;
import com.divami.familyleague.domain.PredictionType;
import com.divami.familyleague.domain.Season;
import com.divami.familyleague.domain.User;
import com.divami.familyleague.domain.type.AnswerKind;
import com.divami.familyleague.domain.type.PredictedOutcome;
import com.divami.familyleague.exception.InvalidStateException;
import com.divami.familyleague.repository.MatchPredictionRepository;
import com.divami.familyleague.repository.MatchRepository;
import com.divami.familyleague.repository.PlayerRepository;
import com.divami.familyleague.repository.PredictionTypeRepository;
import com.divami.familyleague.repository.UserRepository;
import com.divami.familyleague.web.dto.MatchPredictionResponse;
import com.divami.familyleague.web.dto.SubmitMatchPredictionRequest;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class MatchPredictionServiceImplTest {

    @Mock MatchPredictionRepository predictionRepository;
    @Mock MatchRepository matchRepository;
    @Mock PredictionTypeRepository predictionTypeRepository;
    @Mock PlayerRepository playerRepository;
    @Mock UserRepository userRepository;
    @Mock AuditorAware<UUID> auditorAware;

    private final UUID userId = UUID.randomUUID();

    private MatchPredictionServiceImpl service() {
        return new MatchPredictionServiceImpl(predictionRepository, matchRepository,
                predictionTypeRepository, playerRepository, userRepository, auditorAware);
    }

    private Match openMatch() {
        Season season = new Season();
        season.setId(UUID.randomUUID());
        Match m = new Match();
        m.setId(1L);
        m.setSeason(season);
        m.setPredictionLockAt(OffsetDateTime.now().plusHours(2)); // window open
        return m;
    }

    private PredictionType winnerType() {
        PredictionType t = new PredictionType();
        t.setId(1);
        t.setCode("WINNER");
        t.setAnswerKind(AnswerKind.TEAM_SLOT);
        return t;
    }

    @Test
    void submit_winnerHome_persistsOutcome() {
        Match m = openMatch();
        User user = new User();
        user.setId(userId);
        user.setAvatarName("Alice");
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(userId));
        when(matchRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(m));
        when(predictionTypeRepository.findByCodeAndDeletedFalse("WINNER")).thenReturn(Optional.of(winnerType()));
        when(predictionRepository.findByMatch_IdAndUser_IdAndPredictionType_IdAndDeletedFalse(1L, userId, 1))
                .thenReturn(Optional.empty());
        when(userRepository.getReferenceById(userId)).thenReturn(user);
        when(predictionRepository.save(any(MatchPrediction.class))).thenAnswer(i -> i.getArgument(0));

        MatchPredictionResponse res = service().submit(1L,
                new SubmitMatchPredictionRequest("WINNER", PredictedOutcome.HOME, null));

        assertThat(res.outcome()).isEqualTo(PredictedOutcome.HOME);
    }

    @Test
    void submit_afterLock_throws() {
        Match m = openMatch();
        m.setPredictionLockAt(OffsetDateTime.now().minusHours(1)); // closed
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(userId));
        when(matchRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(m));
        assertThatThrownBy(() -> service().submit(1L,
                new SubmitMatchPredictionRequest("WINNER", PredictedOutcome.HOME, null)))
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("window is closed");
    }

    @Test
    void submit_drawForNonWinnerType_throws() {
        Match m = openMatch();
        PredictionType toss = winnerType();
        toss.setCode("TOSS");
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(userId));
        when(matchRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(m));
        when(predictionTypeRepository.findByCodeAndDeletedFalse("TOSS")).thenReturn(Optional.of(toss));
        assertThatThrownBy(() -> service().submit(1L,
                new SubmitMatchPredictionRequest("TOSS", PredictedOutcome.DRAW, null)))
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("DRAW");
    }

    @Test
    void submit_playerTypeWithoutPlayerId_throws() {
        Match m = openMatch();
        PredictionType potm = winnerType();
        potm.setCode("PLAYER_OF_MATCH");
        potm.setAnswerKind(AnswerKind.PLAYER);
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(userId));
        when(matchRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(m));
        when(predictionTypeRepository.findByCodeAndDeletedFalse("PLAYER_OF_MATCH")).thenReturn(Optional.of(potm));
        assertThatThrownBy(() -> service().submit(1L,
                new SubmitMatchPredictionRequest("PLAYER_OF_MATCH", PredictedOutcome.HOME, null)))
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("playerId");
    }

    @Test
    void allPredictions_beforeLock_isHidden() {
        Match m = openMatch(); // still open
        when(matchRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(m));
        assertThatThrownBy(() -> service().allPredictions(1L, Pageable.unpaged()))
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("hidden until");
    }

    @Test
    void allPredictions_afterLock_isVisible() {
        Match m = openMatch();
        m.setPredictionLockAt(OffsetDateTime.now().minusHours(1)); // closed -> visible
        when(matchRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(m));
        when(predictionRepository.findByMatch_IdAndDeletedFalse(1L, Pageable.unpaged()))
                .thenReturn(org.springframework.data.domain.Page.empty());
        assertThat(service().allPredictions(1L, Pageable.unpaged())).isEmpty();
    }

    @Test
    void myPredictions_returnsMyRows() {
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(userId));
        when(predictionRepository.findByMatch_IdAndUser_IdAndDeletedFalse(1L, userId))
                .thenReturn(java.util.List.of());
        assertThat(service().myPredictions(1L)).isEmpty();
    }

    @Test
    void submit_existingPrediction_isUpdatedInPlace() {
        Match m = openMatch();
        MatchPrediction existing = new MatchPrediction();
        existing.setMatch(m);
        User user = new User();
        user.setId(userId);
        user.setAvatarName("Alice");
        existing.setUser(user);
        existing.setPredictionType(winnerType());
        existing.setPredictedOutcome(PredictedOutcome.HOME);
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(userId));
        when(matchRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(m));
        when(predictionTypeRepository.findByCodeAndDeletedFalse("WINNER")).thenReturn(Optional.of(winnerType()));
        when(predictionRepository.findByMatch_IdAndUser_IdAndPredictionType_IdAndDeletedFalse(1L, userId, 1))
                .thenReturn(Optional.of(existing));
        when(predictionRepository.save(any(MatchPrediction.class))).thenAnswer(i -> i.getArgument(0));

        MatchPredictionResponse res = service().submit(1L,
                new SubmitMatchPredictionRequest("WINNER", PredictedOutcome.AWAY, null));

        assertThat(res.outcome()).isEqualTo(PredictedOutcome.AWAY); // overwritten, no new row created
    }

    @Test
    void submit_playerOfMatch_setsAnswerPlayer() {
        Match m = openMatch();
        PredictionType potm = winnerType();
        potm.setCode("PLAYER_OF_MATCH");
        potm.setAnswerKind(AnswerKind.PLAYER);
        UUID playerId = UUID.randomUUID();
        com.divami.familyleague.domain.Player player = new com.divami.familyleague.domain.Player();
        player.setId(playerId);
        User user = new User();
        user.setId(userId);
        user.setAvatarName("Alice");
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(userId));
        when(matchRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(m));
        when(predictionTypeRepository.findByCodeAndDeletedFalse("PLAYER_OF_MATCH")).thenReturn(Optional.of(potm));
        when(playerRepository.findByIdAndDeletedFalse(playerId)).thenReturn(Optional.of(player));
        when(predictionRepository.findByMatch_IdAndUser_IdAndPredictionType_IdAndDeletedFalse(1L, userId, 1))
                .thenReturn(Optional.empty());
        when(userRepository.getReferenceById(userId)).thenReturn(user);
        when(predictionRepository.save(any(MatchPrediction.class))).thenAnswer(i -> i.getArgument(0));

        MatchPredictionResponse res = service().submit(1L,
                new SubmitMatchPredictionRequest("PLAYER_OF_MATCH", null, playerId));

        assertThat(res.playerId()).isEqualTo(playerId);
    }
}
