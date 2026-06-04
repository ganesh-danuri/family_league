package com.divami.familyleague.service;

import com.divami.familyleague.domain.Season;
import com.divami.familyleague.repository.LeaderboardEntryRepository;
import com.divami.familyleague.repository.SeasonRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Runs the leaderboard recompute off the request thread, only after the publishing transaction has
 * committed (vision 26). Decoupling this from the publish means a recompute failure no longer rolls
 * back the published result/standings — it is logged and the leaderboard stays at its prior value
 * until the next publish. The admin "leaderboard ready" email is sent only after the recompute
 * succeeds, so the notification reflects a completed calculation.
 */
@Component
public class LeaderboardRecomputeListener {

    private static final Logger log = LoggerFactory.getLogger(LeaderboardRecomputeListener.class);

    private final LeaderboardEntryRepository leaderboardEntryRepository;
    private final SeasonRepository seasonRepository;
    private final NotificationService notificationService;

    public LeaderboardRecomputeListener(LeaderboardEntryRepository leaderboardEntryRepository,
                                        SeasonRepository seasonRepository,
                                        NotificationService notificationService) {
        this.leaderboardEntryRepository = leaderboardEntryRepository;
        this.seasonRepository = seasonRepository;
        this.notificationService = notificationService;
    }

    @Async("leaderboardExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onRecomputeRequested(LeaderboardRecomputeRequested event) {
        try {
            leaderboardEntryRepository.recomputeForSeason(event.seasonId());
            Season season = seasonRepository.findByIdAndDeletedFalse(event.seasonId()).orElse(null);
            if (season != null) {
                notificationService.notifyLeaderboardReady(season);
            }
        } catch (RuntimeException e) {
            log.error("Async leaderboard recompute failed for season {}; leaderboard left unchanged",
                    event.seasonId(), e);
        }
    }
}
