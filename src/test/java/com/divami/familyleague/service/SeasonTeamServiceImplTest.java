package com.divami.familyleague.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.divami.familyleague.domain.Season;
import com.divami.familyleague.domain.SeasonTeam;
import com.divami.familyleague.domain.Team;
import com.divami.familyleague.domain.type.SeasonStatus;
import com.divami.familyleague.exception.DuplicateResourceException;
import com.divami.familyleague.exception.InvalidStateException;
import com.divami.familyleague.repository.SeasonRepository;
import com.divami.familyleague.repository.SeasonTeamRepository;
import com.divami.familyleague.repository.TeamRepository;
import com.divami.familyleague.web.dto.AddSeasonTeamRequest;
import com.divami.familyleague.web.dto.SeasonTeamResponse;
import com.divami.familyleague.web.dto.UpdateSeasonTeamRequest;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.AuditorAware;

@ExtendWith(MockitoExtension.class)
class SeasonTeamServiceImplTest {

    @Mock SeasonTeamRepository seasonTeamRepository;
    @Mock SeasonRepository seasonRepository;
    @Mock TeamRepository teamRepository;
    @Mock AuditorAware<UUID> auditorAware;

    private SeasonTeamServiceImpl service() {
        return new SeasonTeamServiceImpl(seasonTeamRepository, seasonRepository, teamRepository, auditorAware);
    }

    private Season season(SeasonStatus status) {
        Season s = new Season();
        s.setId(UUID.randomUUID());
        s.setStatus(status);
        return s;
    }

    private Team team() {
        Team t = new Team();
        t.setId(UUID.randomUUID());
        t.setCanonicalName("CSK");
        return t;
    }

    @Test
    void addTeam_ok() {
        Season s = season(SeasonStatus.DRAFT);
        Team t = team();
        when(seasonRepository.findByIdAndDeletedFalse(s.getId())).thenReturn(Optional.of(s));
        when(teamRepository.findByIdAndDeletedFalse(t.getId())).thenReturn(Optional.of(t));
        when(seasonTeamRepository.existsBySeason_IdAndTeam_IdAndDeletedFalse(s.getId(), t.getId())).thenReturn(false);
        when(seasonTeamRepository.save(any(SeasonTeam.class))).thenAnswer(i -> i.getArgument(0));

        SeasonTeamResponse res = service().addTeam(s.getId(), new AddSeasonTeamRequest(t.getId(), "Super Kings"));

        assertThat(res.displayName()).isEqualTo("Super Kings");
    }

    @Test
    void addTeam_closedSeason_throws() {
        Season s = season(SeasonStatus.CLOSED);
        when(seasonRepository.findByIdAndDeletedFalse(s.getId())).thenReturn(Optional.of(s));
        assertThatThrownBy(() -> service().addTeam(s.getId(), new AddSeasonTeamRequest(UUID.randomUUID(), "X")))
                .isInstanceOf(InvalidStateException.class);
    }

    @Test
    void addTeam_duplicate_throws() {
        Season s = season(SeasonStatus.DRAFT);
        Team t = team();
        when(seasonRepository.findByIdAndDeletedFalse(s.getId())).thenReturn(Optional.of(s));
        when(teamRepository.findByIdAndDeletedFalse(t.getId())).thenReturn(Optional.of(t));
        when(seasonTeamRepository.existsBySeason_IdAndTeam_IdAndDeletedFalse(s.getId(), t.getId())).thenReturn(true);
        assertThatThrownBy(() -> service().addTeam(s.getId(), new AddSeasonTeamRequest(t.getId(), "X")))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void updateDisplayName_ok() {
        Season s = season(SeasonStatus.OPEN);
        SeasonTeam st = new SeasonTeam();
        st.setId(UUID.randomUUID());
        st.setSeason(s);
        st.setTeam(team());
        when(seasonTeamRepository.findByIdAndDeletedFalse(st.getId())).thenReturn(Optional.of(st));
        when(seasonTeamRepository.save(any(SeasonTeam.class))).thenAnswer(i -> i.getArgument(0));
        SeasonTeamResponse res = service().updateDisplayName(st.getId(), new UpdateSeasonTeamRequest("New Name"));
        assertThat(res.displayName()).isEqualTo("New Name");
    }

    @Test
    void updateDisplayName_closedSeason_throws() {
        SeasonTeam st = new SeasonTeam();
        st.setId(UUID.randomUUID());
        st.setSeason(season(SeasonStatus.CLOSED));
        when(seasonTeamRepository.findByIdAndDeletedFalse(st.getId())).thenReturn(Optional.of(st));
        assertThatThrownBy(() -> service().updateDisplayName(st.getId(), new UpdateSeasonTeamRequest("X")))
                .isInstanceOf(InvalidStateException.class);
        verify(seasonTeamRepository, never()).save(any());
    }

    @Test
    void remove_softDeletes() {
        SeasonTeam st = new SeasonTeam();
        st.setId(UUID.randomUUID());
        st.setSeason(season(SeasonStatus.DRAFT));
        when(seasonTeamRepository.findByIdAndDeletedFalse(st.getId())).thenReturn(Optional.of(st));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.empty());
        service().remove(st.getId());
        assertThat(st.isDeleted()).isTrue();
    }
}
