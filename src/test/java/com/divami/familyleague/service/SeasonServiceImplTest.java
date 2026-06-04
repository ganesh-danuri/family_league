package com.divami.familyleague.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.divami.familyleague.domain.League;
import com.divami.familyleague.domain.Season;
import com.divami.familyleague.domain.type.SeasonStatus;
import com.divami.familyleague.exception.DuplicateResourceException;
import com.divami.familyleague.exception.InvalidStateException;
import com.divami.familyleague.exception.ResourceNotFoundException;
import com.divami.familyleague.repository.LeagueRepository;
import com.divami.familyleague.repository.MatchRepository;
import com.divami.familyleague.repository.SeasonRepository;
import com.divami.familyleague.web.dto.CreateSeasonRequest;
import com.divami.familyleague.web.dto.SeasonResponse;
import com.divami.familyleague.web.dto.UpdateSeasonRequest;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.AuditorAware;

@ExtendWith(MockitoExtension.class)
class SeasonServiceImplTest {

    private static final long LEAGUE_LOCK_HOURS = 4;

    @Mock SeasonRepository seasonRepository;
    @Mock LeagueRepository leagueRepository;
    @Mock MatchRepository matchRepository;
    @Mock AuditorAware<UUID> auditorAware;

    private SeasonServiceImpl service() {
        return new SeasonServiceImpl(seasonRepository, leagueRepository, matchRepository,
                auditorAware, LEAGUE_LOCK_HOURS);
    }

    private Season season(SeasonStatus status) {
        League league = new League();
        league.setId(UUID.randomUUID());
        league.setName("IPL");
        Season s = new Season();
        s.setId(UUID.randomUUID());
        s.setLeague(league);
        s.setName("2026");
        s.setStatus(status);
        return s;
    }

    @Test
    void create_savesSeasonInDraft() {
        UUID leagueId = UUID.randomUUID();
        League league = new League();
        league.setId(leagueId);
        when(leagueRepository.findByIdAndDeletedFalse(leagueId)).thenReturn(Optional.of(league));
        when(seasonRepository.existsByLeague_IdAndNameAndDeletedFalse(leagueId, "2026")).thenReturn(false);
        when(seasonRepository.save(any(Season.class))).thenAnswer(i -> i.getArgument(0));

        SeasonResponse res = service().create(leagueId, new CreateSeasonRequest("2026"));

        assertThat(res.status()).isEqualTo(SeasonStatus.DRAFT);
        assertThat(res.name()).isEqualTo("2026");
    }

    @Test
    void create_duplicateName_throws() {
        UUID leagueId = UUID.randomUUID();
        when(leagueRepository.findByIdAndDeletedFalse(leagueId)).thenReturn(Optional.of(new League()));
        when(seasonRepository.existsByLeague_IdAndNameAndDeletedFalse(leagueId, "2026")).thenReturn(true);

        assertThatThrownBy(() -> service().create(leagueId, new CreateSeasonRequest("2026")))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void create_leagueNotFound_throws() {
        UUID leagueId = UUID.randomUUID();
        when(leagueRepository.findByIdAndDeletedFalse(leagueId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().create(leagueId, new CreateSeasonRequest("2026")))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void changeStatus_draftToOpen_setsLockFourHoursBeforeFirstMatch() {
        Season s = season(SeasonStatus.DRAFT);
        OffsetDateTime firstMatch = OffsetDateTime.parse("2026-04-01T19:00:00Z");
        when(seasonRepository.findByIdAndDeletedFalse(s.getId())).thenReturn(Optional.of(s));
        when(matchRepository.findEarliestStartBySeason(s.getId())).thenReturn(firstMatch);
        when(seasonRepository.save(any(Season.class))).thenAnswer(i -> i.getArgument(0));

        SeasonResponse res = service().changeStatus(s.getId(), SeasonStatus.OPEN);

        assertThat(res.status()).isEqualTo(SeasonStatus.OPEN);
        assertThat(res.leaguePredictionLockAt()).isEqualTo(firstMatch.minusHours(LEAGUE_LOCK_HOURS));
    }

    @Test
    void changeStatus_openWithNoSchedule_throws() {
        Season s = season(SeasonStatus.DRAFT);
        when(seasonRepository.findByIdAndDeletedFalse(s.getId())).thenReturn(Optional.of(s));
        when(matchRepository.findEarliestStartBySeason(s.getId())).thenReturn(null);

        assertThatThrownBy(() -> service().changeStatus(s.getId(), SeasonStatus.OPEN))
                .isInstanceOf(InvalidStateException.class);
        verify(seasonRepository, never()).save(any());
    }

    @Test
    void changeStatus_illegalSkip_draftToLocked_throws() {
        Season s = season(SeasonStatus.DRAFT);
        when(seasonRepository.findByIdAndDeletedFalse(s.getId())).thenReturn(Optional.of(s));

        assertThatThrownBy(() -> service().changeStatus(s.getId(), SeasonStatus.LOCKED))
                .isInstanceOf(InvalidStateException.class);
    }

    @Test
    void changeStatus_closedIsTerminal_throws() {
        Season s = season(SeasonStatus.CLOSED);
        when(seasonRepository.findByIdAndDeletedFalse(s.getId())).thenReturn(Optional.of(s));

        assertThatThrownBy(() -> service().changeStatus(s.getId(), SeasonStatus.OPEN))
                .isInstanceOf(InvalidStateException.class);
    }

    @Test
    void update_closedSeason_throwsImmutable() {
        Season s = season(SeasonStatus.CLOSED);
        when(seasonRepository.findByIdAndDeletedFalse(s.getId())).thenReturn(Optional.of(s));

        assertThatThrownBy(() -> service().update(s.getId(), new UpdateSeasonRequest("new")))
                .isInstanceOf(InvalidStateException.class);
    }

    @Test
    void update_renamesActiveSeason() {
        Season s = season(SeasonStatus.OPEN);
        when(seasonRepository.findByIdAndDeletedFalse(s.getId())).thenReturn(Optional.of(s));
        when(seasonRepository.save(any(Season.class))).thenAnswer(i -> i.getArgument(0));
        SeasonResponse res = service().update(s.getId(), new UpdateSeasonRequest("2027"));
        assertThat(res.name()).isEqualTo("2027");
    }

    @Test
    void changeStatus_lockedToClosed_ok() {
        Season s = season(SeasonStatus.LOCKED);
        when(seasonRepository.findByIdAndDeletedFalse(s.getId())).thenReturn(Optional.of(s));
        when(seasonRepository.save(any(Season.class))).thenAnswer(i -> i.getArgument(0));
        SeasonResponse res = service().changeStatus(s.getId(), SeasonStatus.CLOSED);
        assertThat(res.status()).isEqualTo(SeasonStatus.CLOSED);
    }

    @Test
    void get_returnsSeason() {
        Season s = season(SeasonStatus.OPEN);
        when(seasonRepository.findByIdAndDeletedFalse(s.getId())).thenReturn(Optional.of(s));
        assertThat(service().get(s.getId()).status()).isEqualTo(SeasonStatus.OPEN);
    }

    @Test
    void get_notFound_throws() {
        UUID id = UUID.randomUUID();
        when(seasonRepository.findByIdAndDeletedFalse(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().get(id)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void listByLeague_mapsPage() {
        UUID leagueId = UUID.randomUUID();
        when(seasonRepository.findByLeague_IdAndDeletedFalse(eq(leagueId), any()))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(java.util.List.of(season(SeasonStatus.DRAFT))));
        assertThat(service().listByLeague(leagueId, org.springframework.data.domain.Pageable.unpaged())).hasSize(1);
    }

    @Test
    void delete_softDeletes() {
        Season s = season(SeasonStatus.DRAFT);
        when(seasonRepository.findByIdAndDeletedFalse(s.getId())).thenReturn(Optional.of(s));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.empty());
        service().delete(s.getId());
        assertThat(s.isDeleted()).isTrue();
    }
}
