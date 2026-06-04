package com.divami.familyleague.service;

import com.divami.familyleague.domain.EmailLog;
import com.divami.familyleague.domain.type.EmailStatus;
import com.divami.familyleague.repository.EmailLogRepository;
import java.time.OffsetDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Drains the email outbox on a fixed schedule. Claims a batch of due PENDING rows with
 * FOR UPDATE SKIP LOCKED (multi-instance safe), renders + sends each, and marks SENT/FAILED.
 * Status updates persist via dirty checking at tx commit. A single bad row can't sink the batch.
 */
@Component
public class EmailDispatcher {

    private static final Logger log = LoggerFactory.getLogger(EmailDispatcher.class);

    private final EmailLogRepository emailLogRepository;
    private final NotificationService notificationService;
    private final EmailSender emailSender;
    private final int batchSize;

    public EmailDispatcher(EmailLogRepository emailLogRepository, NotificationService notificationService,
                           EmailSender emailSender,
                           @Value("${notifications.dispatch-batch-size:100}") int batchSize) {
        this.emailLogRepository = emailLogRepository;
        this.notificationService = notificationService;
        this.emailSender = emailSender;
        this.batchSize = batchSize;
    }

    @Scheduled(fixedDelayString = "${notifications.dispatch-interval-ms:60000}")
    @Transactional
    public void dispatch() {
        List<EmailLog> due = emailLogRepository.claimDue(batchSize);
        if (due.isEmpty()) {
            return;
        }
        int sent = 0;
        int failed = 0;
        for (EmailLog row : due) {
            try {
                RenderedEmail msg = notificationService.render(row);
                emailSender.send(msg.toEmail(), msg.subject(), msg.body());
                row.setStatus(EmailStatus.SENT);
                row.setSentAt(OffsetDateTime.now());
                sent++;
            } catch (Exception e) {
                row.setStatus(EmailStatus.FAILED);
                failed++;
                log.warn("Failed to send email log id={}: {}", row.getId(), e.getMessage());
            }
        }
        log.info("Email dispatch tick: {} sent, {} failed", sent, failed);
    }
}
