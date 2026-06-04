package com.divami.familyleague.service;

import com.divami.familyleague.repository.EmailLogRepository;
import com.divami.familyleague.repository.EmailTemplateRepository;
import com.divami.familyleague.repository.MatchRepository;
import java.time.OffsetDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Time-driven reminders (vision: warn users before a match closes if they have not predicted).
 * Each tick finds matches whose prediction window closes within the lead horizon and enqueues a
 * PREDICTION_REMINDER for every active user who has not predicted — done as one set-based INSERT
 * per match (scales) and de-duped against reminders already sent for that match.
 */
@Component
public class PredictionReminderJob {

    private static final Logger log = LoggerFactory.getLogger(PredictionReminderJob.class);

    private final MatchRepository matchRepository;
    private final EmailLogRepository emailLogRepository;
    private final EmailTemplateRepository templateRepository;
    private final long leadHours;

    public PredictionReminderJob(MatchRepository matchRepository, EmailLogRepository emailLogRepository,
                                 EmailTemplateRepository templateRepository,
                                 @Value("${notifications.reminder-lead-hours:3}") long leadHours) {
        this.matchRepository = matchRepository;
        this.emailLogRepository = emailLogRepository;
        this.templateRepository = templateRepository;
        this.leadHours = leadHours;
    }

    @Scheduled(fixedDelayString = "${notifications.reminder-interval-ms:300000}")
    @Transactional
    public void scan() {
        OffsetDateTime now = OffsetDateTime.now();
        List<Long> matchIds = matchRepository.findIdsLockingBetween(now, now.plusHours(leadHours));
        if (matchIds.isEmpty()) {
            return;
        }
        Integer templateId = templateRepository.findByCodeAndDeletedFalse("PREDICTION_REMINDER")
                .orElseThrow(() -> new IllegalStateException("Missing PREDICTION_REMINDER template"))
                .getId();
        int enqueued = 0;
        for (Long matchId : matchIds) {
            enqueued += emailLogRepository.enqueuePredictionReminders(matchId, templateId);
        }
        log.info("Reminder scan: {} match(es) closing soon, {} reminder(s) enqueued", matchIds.size(), enqueued);
    }
}
