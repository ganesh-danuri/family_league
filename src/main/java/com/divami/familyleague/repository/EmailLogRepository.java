package com.divami.familyleague.repository;

import com.divami.familyleague.domain.EmailLog;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmailLogRepository extends JpaRepository<EmailLog, Long> {

    /**
     * Claim a batch of due, unsent emails for this dispatcher tick. FOR UPDATE SKIP LOCKED lets
     * multiple app instances poll the same outbox without sending an email twice (each row is
     * locked for the claiming transaction; peers skip it). Ordered oldest-first.
     */
    @Query(value = """
            SELECT * FROM email_log
            WHERE status = 'PENDING'::email_status
              AND scheduled_at <= now()
              AND deleted = false
            ORDER BY scheduled_at
            LIMIT :limit
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<EmailLog> claimDue(@Param("limit") int limit);

    /**
     * Set-based reminder enqueue (scale move): one INSERT...SELECT writes a PREDICTION_REMINDER row
     * for every active user who has NOT predicted this match and has not already been reminded for it.
     */
    @Modifying
    @Query(value = """
            INSERT INTO email_log (to_user_id, event_type, template_id, params, status, scheduled_at)
            SELECT u.id,
                   'PREDICTION_REMINDER'::email_event_type,
                   :templateId,
                   jsonb_build_object(
                       'matchId', m.id,
                       'avatarName', u.avatar_name,
                       'startTime', to_char(m.start_time AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS"Z"')),
                   'PENDING'::email_status,
                   now()
            FROM match m
            CROSS JOIN app_user u
            WHERE m.id = :matchId
              AND u.deleted = false
              AND NOT EXISTS (
                  SELECT 1 FROM match_prediction mp
                  WHERE mp.match_id = m.id AND mp.user_id = u.id AND mp.deleted = false)
              AND NOT EXISTS (
                  SELECT 1 FROM email_log el
                  WHERE el.to_user_id = u.id
                    AND el.event_type = 'PREDICTION_REMINDER'::email_event_type
                    AND el.deleted = false
                    AND (el.params->>'matchId')::bigint = m.id)
            """, nativeQuery = true)
    int enqueuePredictionReminders(@Param("matchId") Long matchId, @Param("templateId") Integer templateId);
}
