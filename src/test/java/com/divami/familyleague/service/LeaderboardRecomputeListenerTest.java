package com.divami.familyleague.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.divami.familyleague.domain.Season;
import com.divami.familyleague.repository.LeaderboardEntryRepository;
import com.divami.familyleague.repository.SeasonRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LeaderboardRecomputeListenerTest {

    @Mock LeaderboardEntryRepository leaderboardEntryRepository;
    @Mock SeasonRepository seasonRepository;
    @Mock NotificationService notificationService;

    private LeaderboardRecomputeListener listener() {
        return new LeaderboardRecomputeListener(leaderboardEntryRepository, seasonRepository, notificationService);
    }

    @Test
    void onRecompute_recomputesAndNotifies() {
        UUID seasonId = UUID.randomUUID();
        Season season = new Season();
        season.setId(seasonId);
        when(seasonRepository.findByIdAndDeletedFalse(seasonId)).thenReturn(Optional.of(season));

        listener().onRecomputeRequested(new LeaderboardRecomputeRequested(seasonId));

        verify(leaderboardEntryRepository).recomputeForSeason(seasonId);
        verify(notificationService).notifyLeaderboardReady(season);
    }

    @Test
    void onRecompute_seasonMissing_skipsNotification() {
        UUID seasonId = UUID.randomUUID();
        when(seasonRepository.findByIdAndDeletedFalse(seasonId)).thenReturn(Optional.empty());

        listener().onRecomputeRequested(new LeaderboardRecomputeRequested(seasonId));

        verify(leaderboardEntryRepository).recomputeForSeason(seasonId);
        verify(notificationService, never()).notifyLeaderboardReady(any());
    }

    @Test
    void onRecompute_recomputeFails_isSwallowed_andDoesNotNotify() {
        UUID seasonId = UUID.randomUUID();
        when(leaderboardEntryRepository.recomputeForSeason(seasonId))
                .thenThrow(new RuntimeException("db down"));

        assertThatCode(() -> listener().onRecomputeRequested(new LeaderboardRecomputeRequested(seasonId)))
                .doesNotThrowAnyException();
        verify(notificationService, never()).notifyLeaderboardReady(any());
    }
}
