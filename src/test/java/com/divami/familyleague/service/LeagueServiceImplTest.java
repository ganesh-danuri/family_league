package com.divami.familyleague.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.divami.familyleague.domain.League;
import com.divami.familyleague.exception.DuplicateResourceException;
import com.divami.familyleague.exception.ResourceNotFoundException;
import com.divami.familyleague.repository.LeagueRepository;
import com.divami.familyleague.web.dto.CreateLeagueRequest;
import com.divami.familyleague.web.dto.LeagueResponse;
import com.divami.familyleague.web.dto.UpdateLeagueRequest;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.AuditorAware;

@ExtendWith(MockitoExtension.class)
class LeagueServiceImplTest {

    @Mock LeagueRepository repo;
    @Mock AuditorAware<UUID> auditorAware;

    private LeagueServiceImpl service() {
        return new LeagueServiceImpl(repo, auditorAware);
    }

    private League league(String name) {
        League l = new League();
        l.setId(UUID.randomUUID());
        l.setName(name);
        return l;
    }

    @Test
    void create_ok() {
        when(repo.existsByNameAndDeletedFalse("IPL")).thenReturn(false);
        when(repo.save(any(League.class))).thenAnswer(i -> i.getArgument(0));
        LeagueResponse res = service().create(new CreateLeagueRequest("IPL", "desc"));
        assertThat(res.name()).isEqualTo("IPL");
    }

    @Test
    void create_duplicate_throws() {
        when(repo.existsByNameAndDeletedFalse("IPL")).thenReturn(true);
        assertThatThrownBy(() -> service().create(new CreateLeagueRequest("IPL", null)))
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
    void update_sameNameDifferentCase_doesNotTriggerDuplicateCheck() {
        League l = league("IPL");
        when(repo.findByIdAndDeletedFalse(l.getId())).thenReturn(Optional.of(l));
        when(repo.save(any(League.class))).thenAnswer(i -> i.getArgument(0));
        LeagueResponse res = service().update(l.getId(), new UpdateLeagueRequest("ipl", "d"));
        assertThat(res.name()).isEqualTo("ipl");
        verify(repo, never()).existsByNameAndDeletedFalse(any());
    }

    @Test
    void update_renameToExisting_throws() {
        League l = league("IPL");
        when(repo.findByIdAndDeletedFalse(l.getId())).thenReturn(Optional.of(l));
        when(repo.existsByNameAndDeletedFalse("BBL")).thenReturn(true);
        assertThatThrownBy(() -> service().update(l.getId(), new UpdateLeagueRequest("BBL", null)))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void delete_softDeletes() {
        League l = league("IPL");
        UUID actor = UUID.randomUUID();
        when(repo.findByIdAndDeletedFalse(l.getId())).thenReturn(Optional.of(l));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(actor));
        service().delete(l.getId());
        ArgumentCaptor<League> captor = ArgumentCaptor.forClass(League.class);
        verify(repo).save(captor.capture());
        assertThat(captor.getValue().isDeleted()).isTrue();
        assertThat(captor.getValue().getDeletedBy()).isEqualTo(actor);
    }
}
