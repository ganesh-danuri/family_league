-- V6: Seed reusable email templates. Body is rendered from template + EmailLog.params at send (D16).
-- Templates are content (not secrets), so seeding here is fine (unlike credentials — vision 139).
-- Placeholders use {{key}} and are filled from the per-row params jsonb.

INSERT INTO email_template (code, subject_template, body_template) VALUES
    ('PREDICTION_REMINDER',
     'Your prediction for match #{{matchId}} closes soon',
     'Hi {{avatarName}}, the match starting {{startTime}} locks for predictions soon and you have not predicted yet. Get your picks in before it closes.'),
    ('RESULT_ALERT',
     'Results published for match #{{matchId}}',
     'Results for match #{{matchId}} ({{homeTeam}} vs {{awayTeam}}) have been published and scoring is complete.'),
    ('LEADERBOARD_READY',
     'Leaderboard updated for {{seasonName}}',
     'The leaderboard for {{seasonName}} has been recalculated after the latest confirmed result.'),
    ('BULK',
     '{{subject}}',
     '{{message}}');
