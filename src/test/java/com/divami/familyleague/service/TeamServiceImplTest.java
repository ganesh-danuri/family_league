package com.divami.familyleague.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.divami.familyleague.domain.Team;
import com.divami.familyleague.exception.DuplicateResourceException;
import com.divami.familyleague.exception.ResourceNotFoundException;
import com.divami.familyleague.repository.TeamRepository;
import com.divami.familyleague.web.dto.CreateTeamRequest;
import com.divami.familyleague.web.dto.TeamResponse;
import com.divami.familyleague.web.dto.UpdateTeamRequest;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.AuditorAware;

@ExtendWith(MockitoExtension.class)
class TeamServiceImplTest {

    @Mock TeamRepository repo;
    @Mock AuditorAware<UUID> auditorAware;

    private TeamServiceImpl service() {
        return new TeamServiceImpl(repo, auditorAware);
    }

    private Team team(String name) {
        Team t = new Team();
        t.setId(UUID.randomUUID());
        t.setCanonicalName(name);
        return t;
    }

    @Test
    void create_ok() {
        when(repo.existsByCanonicalNameAndDeletedFalse("CSK")).thenReturn(false);
        when(repo.save(any(Team.class))).thenAnswer(i -> i.getArgument(0));
        TeamResponse res = service().create(new CreateTeamRequest("CSK", "ref-1"));
        assertThat(res.canonicalName()).isEqualTo("CSK");
    }

    @Test
    void create_duplicate_throws() {
        when(repo.existsByCanonicalNameAndDeletedFalse("CSK")).thenReturn(true);
        assertThatThrownBy(() -> service().create(new CreateTeamRequest("CSK", null)))
                .isInstanceOf(DuplicateResourceException.class);
        verify(repo, never()).save(any());
    }

    @Test
    void get_notFound_throws() {
        UUID id = UUID.randomUUID();
        when(repo.findByIdAndDeletedFalse(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().get(id)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void update_renameToExisting_throws() {
        Team t = team("CSK");
        when(repo.findByIdAndDeletedFalse(t.getId())).thenReturn(Optional.of(t));
        when(repo.existsByCanonicalNameAndDeletedFalse("MI")).thenReturn(true);
        assertThatThrownBy(() -> service().update(t.getId(), new UpdateTeamRequest("MI", null)))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void delete_softDeletes() {
        Team t = team("CSK");
        when(repo.findByIdAndDeletedFalse(t.getId())).thenReturn(Optional.of(t));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.empty());
        service().delete(t.getId());
        ArgumentCaptor<Team> captor = ArgumentCaptor.forClass(Team.class);
        verify(repo).save(captor.capture());
        assertThat(captor.getValue().isDeleted()).isTrue();
    }
}
