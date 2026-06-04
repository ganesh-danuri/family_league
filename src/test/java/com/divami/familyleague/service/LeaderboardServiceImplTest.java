package com.divami.familyleague.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.divami.familyleague.domain.Season;
import com.divami.familyleague.exception.ResourceNotFoundException;
import com.divami.familyleague.repository.LeaderboardEntryRepository;
import com.divami.familyleague.repository.SeasonRepository;
import com.divami.familyleague.web.dto.LeaderboardEntryResponse;
import com.divami.familyleague.web.dto.LeaderboardRow;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class LeaderboardServiceImplTest {

    @Mock LeaderboardEntryRepository leaderboardEntryRepository;
    @Mock SeasonRepository seasonRepository;

    private LeaderboardServiceImpl service() {
        return new LeaderboardServiceImpl(leaderboardEntryRepository, seasonRepository);
    }

    @Test
    void getLeaderboard_seasonNotFound_throws() {
        UUID seasonId = UUID.randomUUID();
        when(seasonRepository.findByIdAndDeletedFalse(seasonId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().getLeaderboard(seasonId, Pageable.unpaged()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getLeaderboard_computesRankFromRowOrder() {
        UUID seasonId = UUID.randomUUID();
        when(seasonRepository.findByIdAndDeletedFalse(seasonId)).thenReturn(Optional.of(new Season()));
        UUID u1 = UUID.randomUUID();
        UUID u2 = UUID.randomUUID();
        Pageable pageable = PageRequest.of(0, 10);
        Page<LeaderboardRow> rows = new PageImpl<>(List.of(
                new LeaderboardRow(u1, "a@ex.com", 10),
                new LeaderboardRow(u2, "b@ex.com", 7)), pageable, 2);
        when(leaderboardEntryRepository.leaderboard(eq(seasonId), any())).thenReturn(rows);

        List<LeaderboardEntryResponse> out = service().getLeaderboard(seasonId, pageable).getContent();

        assertThat(out).hasSize(2);
        assertThat(out.get(0).rank()).isEqualTo(1);
        assertThat(out.get(0).totalPoints()).isEqualTo(10);
        assertThat(out.get(1).rank()).isEqualTo(2);
    }

    @Test
    void getLeaderboard_rankIsOffsetOnSecondPage() {
        UUID seasonId = UUID.randomUUID();
        when(seasonRepository.findByIdAndDeletedFalse(seasonId)).thenReturn(Optional.of(new Season()));
        Pageable page2 = PageRequest.of(1, 2); // base = 1*2 = 2 -> first rank = 3
        Page<LeaderboardRow> rows = new PageImpl<>(List.of(
                new LeaderboardRow(UUID.randomUUID(), "c@ex.com", 3)), page2, 5);
        when(leaderboardEntryRepository.leaderboard(eq(seasonId), any())).thenReturn(rows);

        List<LeaderboardEntryResponse> out = service().getLeaderboard(seasonId, page2).getContent();

        assertThat(out.get(0).rank()).isEqualTo(3);
    }
}
