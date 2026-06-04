package com.divami.familyleague.service;

import com.divami.familyleague.domain.EmailLog;
import com.divami.familyleague.domain.Match;
import com.divami.familyleague.domain.Season;
import com.divami.familyleague.domain.type.EmailEventType;
import java.util.List;
import java.util.UUID;

/**
 * Producer side of the email outbox: enqueues PENDING {@link EmailLog} rows. The
 * {@link EmailDispatcher} delivers them. Also renders a row to a {@link RenderedEmail} at send time
 * (body is never stored — D16).
 */
public interface NotificationService {

    /** Alert all admins that a match result was published (vision: admin alerts on results updation). */
    void notifyResultPublished(Match match);

    /** Alert all admins that the leaderboard finished recalculating (vision: async leaderboard -> admin email). */
    void notifyLeaderboardReady(Season season);

    /** Admin bulk messaging: one row per recipient with a custom subject/message (vision 102). */
    int enqueueBulk(List<UUID> userIds, EmailEventType eventType, String subject, String message);

    /** Resolve a row's template + params into a deliverable message. */
    RenderedEmail render(EmailLog log);
}
