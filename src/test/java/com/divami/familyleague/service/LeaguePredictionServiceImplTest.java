package com.divami.familyleague.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.divami.familyleague.domain.LeaguePrediction;
import com.divami.familyleague.domain.Season;
import com.divami.familyleague.domain.SeasonTeam;
import com.divami.familyleague.domain.User;
import com.divami.familyleague.exception.InvalidStateException;
import com.divami.familyleague.exception.ResourceNotFoundException;
import com.divami.familyleague.repository.LeaguePredictionPositionRepository;
import com.divami.familyleague.repository.LeaguePredictionRepository;
import com.divami.familyleague.repository.SeasonRepository;
import com.divami.familyleague.repository.SeasonTeamRepository;
import com.divami.familyleague.repository.UserRepository;
import com.divami.familyleague.web.dto.LeaguePredictionResponse;
import com.divami.familyleague.web.dto.SubmitLeaguePredictionRequest;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class LeaguePredictionServiceImplTest {

    @Mock LeaguePredictionRepository predictionRepository;
    @Mock LeaguePredictionPositionRepository positionRepository;
    @Mock SeasonRepository seasonRepository;
    @Mock SeasonTeamRepository seasonTeamRepository;
    @Mock UserRepository userRepository;
    @Mock AuditorAware<UUID> auditorAware;

    private final UUID userId = UUID.randomUUID();

    private LeaguePredictionServiceImpl service() {
        return new LeaguePredictionServiceImpl(predictionRepository, positionRepository,
                seasonRepository, seasonTeamRepository, userRepository, auditorAware);
    }

    private Season openSeason() {
        Season s = new Season();
        s.setId(UUID.randomUUID());
        s.setLeaguePredictionLockAt(OffsetDateTime.now().plusHours(5)); // window open
        return s;
    }

    private SeasonTeam seasonTeam(UUID id) {
        SeasonTeam st = new SeasonTeam();
        st.setId(id);
        return st;
    }

    @Test
    void submit_newPrediction_ok() {
        Season s = openSeason();
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        User user = new User();
        user.setId(userId);
        user.setAvatarName("Alice");
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(userId));
        when(seasonRepository.findByIdAndDeletedFalse(s.getId())).thenReturn(Optional.of(s));
        when(seasonTeamRepository.findBySeason_IdAndDeletedFalse(s.getId()))
                .thenReturn(List.of(seasonTeam(a), seasonTeam(b)));
        when(predictionRepository.findBySeason_IdAndUser_IdAndDeletedFalse(s.getId(), userId))
                .thenReturn(Optional.empty());
        when(userRepository.getReferenceById(userId)).thenReturn(user);
        when(predictionRepository.save(any(LeaguePrediction.class))).thenAnswer(i -> {
            LeaguePrediction h = i.getArgument(0);
            h.setUser(user);
            return h;
        });
        when(seasonTeamRepository.getReferenceById(a)).thenReturn(seasonTeam(a));
        when(seasonTeamRepository.getReferenceById(b)).thenReturn(seasonTeam(b));

        LeaguePredictionResponse res = service().submit(s.getId(),
                new SubmitLeaguePredictionRequest(List.of(a, b)));

        assertThat(res.rankedSeasonTeamIds()).containsExactly(a, b);
    }

    @Test
    void submit_windowNotOpenYet_throws() {
        Season s = new Season();
        s.setId(UUID.randomUUID());
        s.setLeaguePredictionLockAt(null); // not open
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(userId));
        when(seasonRepository.findByIdAndDeletedFalse(s.getId())).thenReturn(Optional.of(s));
        assertThatThrownBy(() -> service().submit(s.getId(),
                new SubmitLeaguePredictionRequest(List.of(UUID.randomUUID()))))
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("not open yet");
    }

    @Test
    void submit_windowClosed_throws() {
        Season s = new Season();
        s.setId(UUID.randomUUID());
        s.setLeaguePredictionLockAt(OffsetDateTime.now().minusHours(1)); // closed
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(userId));
        when(seasonRepository.findByIdAndDeletedFalse(s.getId())).thenReturn(Optional.of(s));
        assertThatThrownBy(() -> service().submit(s.getId(),
                new SubmitLeaguePredictionRequest(List.of(UUID.randomUUID()))))
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("window is closed");
    }

    @Test
    void submit_duplicateTeam_throws() {
        Season s = openSeason();
        UUID a = UUID.randomUUID();
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(userId));
        when(seasonRepository.findByIdAndDeletedFalse(s.getId())).thenReturn(Optional.of(s));
        assertThatThrownBy(() -> service().submit(s.getId(),
                new SubmitLeaguePredictionRequest(List.of(a, a))))
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("duplicate");
    }

    @Test
    void submit_incompletePermutation_throws() {
        Season s = openSeason();
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(userId));
        when(seasonRepository.findByIdAndDeletedFalse(s.getId())).thenReturn(Optional.of(s));
        when(seasonTeamRepository.findBySeason_IdAndDeletedFalse(s.getId()))
                .thenReturn(List.of(seasonTeam(a), seasonTeam(b)));
        assertThatThrownBy(() -> service().submit(s.getId(),
                new SubmitLeaguePredictionRequest(List.of(a)))) // missing b
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("every season team exactly once");
    }

    @Test
    void myPrediction_notFound_throws() {
        UUID seasonId = UUID.randomUUID();
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(userId));
        when(predictionRepository.findBySeason_IdAndUser_IdAndDeletedFalse(seasonId, userId))
                .thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().myPrediction(seasonId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void allPredictions_beforeLock_isHidden() {
        Season s = openSeason(); // lock in future
        when(seasonRepository.findByIdAndDeletedFalse(s.getId())).thenReturn(Optional.of(s));
        assertThatThrownBy(() -> service().allPredictions(s.getId(), Pageable.unpaged()))
                .isInstanceOf(InvalidStateException.class)
                .hasMessageContaining("hidden until");
    }

    private com.divami.familyleague.domain.User user() {
        com.divami.familyleague.domain.User u = new com.divami.familyleague.domain.User();
        u.setId(userId);
        u.setAvatarName("Alice");
        return u;
    }

    private LeaguePrediction header(Season s) {
        LeaguePrediction h = new LeaguePrediction();
        h.setId(UUID.randomUUID());
        h.setSeason(s);
        h.setUser(user());
        return h;
    }

    @Test
    void myPrediction_returnsHeaderWithOrderedPositions() {
        Season s = openSeason();
        LeaguePrediction h = header(s);
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(userId));
        when(predictionRepository.findBySeason_IdAndUser_IdAndDeletedFalse(s.getId(), userId))
                .thenReturn(Optional.of(h));
        when(positionRepository.findByLeaguePrediction_IdAndDeletedFalseOrderByPositionAsc(h.getId()))
                .thenReturn(List.of());
        assertThat(service().myPrediction(s.getId()).rankedSeasonTeamIds()).isEmpty();
    }

    @Test
    void allPredictions_afterLock_isVisible() {
        Season s = new Season();
        s.setId(UUID.randomUUID());
        s.setLeaguePredictionLockAt(OffsetDateTime.now().minusHours(1)); // closed -> visible
        when(seasonRepository.findByIdAndDeletedFalse(s.getId())).thenReturn(Optional.of(s));
        when(predictionRepository.findBySeason_IdAndDeletedFalse(s.getId(), Pageable.unpaged()))
                .thenReturn(org.springframework.data.domain.Page.empty());
        assertThat(service().allPredictions(s.getId(), Pageable.unpaged())).isEmpty();
    }

    @Test
    void submit_existingHeader_replacesPositions() {
        Season s = openSeason();
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        LeaguePrediction h = header(s);
        com.divami.familyleague.domain.LeaguePredictionPosition old =
                new com.divami.familyleague.domain.LeaguePredictionPosition();
        when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(userId));
        when(seasonRepository.findByIdAndDeletedFalse(s.getId())).thenReturn(Optional.of(s));
        when(seasonTeamRepository.findBySeason_IdAndDeletedFalse(s.getId()))
                .thenReturn(List.of(seasonTeam(a), seasonTeam(b)));
        when(predictionRepository.findBySeason_IdAndUser_IdAndDeletedFalse(s.getId(), userId))
                .thenReturn(Optional.of(h));
        when(positionRepository.findByLeaguePrediction_IdAndDeletedFalseOrderByPositionAsc(h.getId()))
                .thenReturn(new java.util.ArrayList<>(List.of(old)));
        when(seasonTeamRepository.getReferenceById(a)).thenReturn(seasonTeam(a));
        when(seasonTeamRepository.getReferenceById(b)).thenReturn(seasonTeam(b));

        LeaguePredictionResponse res = service().submit(s.getId(),
                new SubmitLeaguePredictionRequest(List.of(a, b)));

        assertThat(res.rankedSeasonTeamIds()).containsExactly(a, b);
        assertThat(old.isDeleted()).isTrue(); // old positions soft-deleted before reinsert
    }
}
