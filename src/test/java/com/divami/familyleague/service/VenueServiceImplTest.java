package com.divami.familyleague.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.divami.familyleague.domain.Venue;
import com.divami.familyleague.exception.ResourceNotFoundException;
import com.divami.familyleague.repository.VenueRepository;
import com.divami.familyleague.web.dto.CreateVenueRequest;
import com.divami.familyleague.web.dto.UpdateVenueRequest;
import com.divami.familyleague.web.dto.VenueResponse;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.AuditorAware;

@ExtendWith(MockitoExtension.class)
class VenueServiceImplTest {

    @Mock VenueRepository repo;
    @Mock AuditorAware<UUID> auditorAware;

    private VenueServiceImpl service() {
        return new VenueServiceImpl(repo, auditorAware);
    }

    @Test
    void create_normalisesCountryToUppercase() {
        when(repo.save(any(Venue.class))).thenAnswer(i -> i.getArgument(0));
        VenueResponse res = service().create(new CreateVenueRequest("Eden", "Kolkata", "in", "Asia/Kolkata", 66000));
        assertThat(res.country()).isEqualTo("IN");
    }

    @Test
    void get_notFound_throws() {
        when(repo.findByIdAndDeletedFalse(7L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().get(7L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void update_appliesNewValues() {
        Venue v = new Venue();
        v.setId(7L);
        v.setName("Old");
        v.setCountry("IN");
        when(repo.findByIdAndDeletedFalse(7L)).thenReturn(Optional.of(v));
        when(repo.save(any(Venue.class))).thenAnswer(i -> i.getArgument(0));
        VenueResponse res = service().update(7L, new UpdateVenueRequest("New", "Mumbai", "in", "Asia/Kolkata", 33000));
        assertThat(res.name()).isEqualTo("New");
        assertThat(res.country()).isEqualTo("IN");
    }

    @Test
    void delete_softDeletes() {
        Venue v = new Venue();
        v.setId(7L);
        when(repo.findByIdAndDeletedFalse(7L)).thenReturn(Optional.of(v));
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.empty());
        service().delete(7L);
        ArgumentCaptor<Venue> captor = ArgumentCaptor.forClass(Venue.class);
        verify(repo).save(captor.capture());
        assertThat(captor.getValue().isDeleted()).isTrue();
    }
}
