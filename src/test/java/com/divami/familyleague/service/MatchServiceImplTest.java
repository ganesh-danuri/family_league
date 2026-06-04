package com.divami.familyleague.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.divami.familyleague.domain.Match;
import com.divami.familyleague.domain.Season;
import com.divami.familyleague.domain.SeasonTeam;
import com.divami.familyleague.domain.Venue;
import com.divami.familyleague.domain.type.MatchStage;
import com.divami.familyleague.domain.type.SeasonStatus;
import com.divami.familyleague.exception.InvalidStateException;
import com.divami.familyleague.repository.MatchRepository;
import com.divami.familyleague.repository.SeasonRepository;
import com.divami.familyleague.repository.SeasonTeamRepository;
import com.divami.familyleague.repository.VenueRepository;
import com.divami.familyleague.web.dto.CreateMatchRequest;
import com.divami.familyleague.web.dto.MatchResponse;
import com.divami.familyleague.web.dto.RescheduleMatchRequest;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.AuditorAware;

@ExtendWith(MockitoExtension.class)
class MatchServiceImplTest {

    private static final long LOCK_HOURS = 1;

    @Mock MatchRepository matchRepository;
    @Mock SeasonRepository seasonRepository;
    @Mock SeasonTeamRepository seasonTeamRepository;
    @Mock VenueRepository venueRepository;
    @Mock AuditorAware<UUID> auditorAware;

    private MatchServiceImpl service() {
        return new MatchServiceImpl(matchRepository, seasonRepository, seasonTeamRepository,
                venueRepository, auditorAware, LOCK_HOURS);
    }

    private Season season(SeasonStatus status) {
        Season s = new Season();
        s.setId(UUID.randomUUID());
        s.setStatus(status);
        return s;
    }

    private SeasonTeam seasonTeam(Season season, String name) {
        SeasonTeam st = new SeasonTeam();
        st.setId(UUID.randomUUID());
        st.setSeason(season);
        st.setDisplayName(name);
        return st;
    }

    private Venue venue() {
        Venue v = new Venue();
        v.setId(9L);
        v.setName("Stadium");
        return v;
    }

    @Test
    void create_ok_setsLockOneHourBeforeStart() {
        Season s = season(SeasonStatus.DRAFT);
        SeasonTeam home = seasonTeam(s, "Home");
        SeasonTeam away = seasonTeam(s, "Away");
        OffsetDateTime start = OffsetDateTime.parse("2026-04-01T19:00:00Z");
        when(seasonRepository.findByIdAndDeletedFalse(s.getId())).thenReturn(Optional.of(s));
        when(seasonTeamRepository.findByIdAndDeletedFalse(home.getId())).thenReturn(Optional.of(home));
        when(seasonTeamRepository.findByIdAndDeletedFalse(away.getId())).thenReturn(Optional.of(away));
        when(venueRepository.findByIdAndDeletedFalse(9L)).thenReturn(Optional.of(venue()));
        when(matchRepository.save(any(Match.class))).thenAnswer(i -> i.getArgument(0));

        MatchResponse res = service().create(s.getId(),
                new CreateMatchRequest(home.getId(), away.getId(), 9L, start, MatchStage.LEAGUE));

        assertThat(res.predictionLockAt()).isEqualTo(start.minusHours(LOCK_HOURS));
    }

    @Test
    void create_seasonNotDraft_throws() {
        Season s = season(SeasonStatus.OPEN);
        when(seasonRepository.findByIdAndDeletedFalse(s.getId())).thenReturn(Optional.of(s));
        assertThatThrownBy(() -> service().create(s.getId(),
                new CreateMatchRequest(UUID.randomUUID(), UUID.randomUUID(), 9L,
                        OffsetDateTime.now().plusDays(1), MatchStage.LEAGUE)))
                .isInstanceOf(InvalidStateException.class);
    }

    @Test
    void create_sameTeams_throws() {
        Season s = season(SeasonStatus.DRAFT);
        UUID team = UUID.randomUUID();
        when(seasonRepository.findByIdAndDeletedFalse(s.getId())).thenReturn(Optional.of(s));
        assertThatThrownBy(() -> service().create(s.getId(),
                new CreateMatchRequest(team, team, 9L, OffsetDateTime.now().plusDays(1), MatchStage.LEAGUE)))
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("two distinct teams");
    }

    @Test
    void create_seasonTeamFromAnotherSeason_throws() {
        Season s = season(SeasonStatus.DRAFT);
        SeasonTeam foreign = seasonTeam(season(SeasonStatus.DRAFT), "Foreign"); // different season
        SeasonTeam away = seasonTeam(s, "Away");
        when(seasonRepository.findByIdAndDeletedFalse(s.getId())).thenReturn(Optional.of(s));
        when(seasonTeamRepository.findByIdAndDeletedFalse(foreign.getId())).thenReturn(Optional.of(foreign));
        assertThatThrownBy(() -> service().create(s.getId(),
                new CreateMatchRequest(foreign.getId(), away.getId(), 9L,
                        OffsetDateTime.now().plusDays(1), MatchStage.LEAGUE)))
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("does not belong to season");
    }

    @Test
    void reschedule_closedSeason_throws() {
        Match m = new Match();
        m.setId(1L);
        m.setSeason(season(SeasonStatus.CLOSED));
        when(matchRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(m));
        assertThatThrownBy(() -> service().reschedule(1L,
                new RescheduleMatchRequest(OffsetDateTime.now().plusDays(1), 9L)))
                .isInstanceOf(InvalidStateException.class);
    }

    /** A match with all relationships populated so MatchResponse.from can map it. */
    private Match populatedMatch(SeasonStatus status) {
        Season s = season(status);
        Match m = new Match();
        m.setId(1L);
        m.setSeason(s);
        m.setHomeSeasonTeam(seasonTeam(s, "Home"));
        m.setAwaySeasonTeam(seasonTeam(s, "Away"));
        m.setVenue(venue());
        return m;
    }

    @Test
    void reschedule_beforeLock_recomputesLock() {
        Match m = populatedMatch(SeasonStatus.OPEN);
        m.setPredictionLockAt(OffsetDateTime.now().plusDays(5)); // not yet locked
        when(matchRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(m));
        when(venueRepository.findByIdAndDeletedFalse(9L)).thenReturn(Optional.of(venue()));
        when(matchRepository.save(any(Match.class))).thenAnswer(i -> i.getArgument(0));

        OffsetDateTime newStart = OffsetDateTime.now().plusDays(10);
        MatchResponse res = service().reschedule(1L, new RescheduleMatchRequest(newStart, 9L));

        assertThat(res.predictionLockAt()).isEqualTo(newStart.minusHours(LOCK_HOURS));
    }

    @Test
    void reschedule_afterLock_keepsOriginalLock_D10() {
        Match m = populatedMatch(SeasonStatus.OPEN);
        OffsetDateTime passedLock = OffsetDateTime.now().minusHours(2); // already locked
        m.setPredictionLockAt(passedLock);
        when(matchRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(m));
        when(venueRepository.findByIdAndDeletedFalse(9L)).thenReturn(Optional.of(venue()));
        when(matchRepository.save(any(Match.class))).thenAnswer(i -> i.getArgument(0));

        MatchResponse res = service().reschedule(1L,
                new RescheduleMatchRequest(OffsetDateTime.now().plusDays(10), 9L));

        assertThat(res.predictionLockAt()).isEqualTo(passedLock); // unchanged
    }

    @Test
    void delete_notDraft_throws() {
        Match m = new Match();
        m.setId(1L);
        m.setSeason(season(SeasonStatus.OPEN));
        when(matchRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(m));
        assertThatThrownBy(() -> service().delete(1L)).isInstanceOf(InvalidStateException.class);
        verify(matchRepository, never()).save(any());
    }

    @Test
    void delete_draft_softDeletes() {
        Match m = new Match();
        m.setId(1L);
        m.setSeason(season(SeasonStatus.DRAFT));
        when(matchRepository.findByIdAndDeletedFalse(1L)).thenReturn(Optional.of(m));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.empty());
        service().delete(1L);
        assertThat(m.isDeleted()).isTrue();
    }
}
