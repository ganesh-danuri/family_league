package com.divami.familyleague.service;

import com.divami.familyleague.domain.EmailLog;
import com.divami.familyleague.domain.EmailTemplate;
import com.divami.familyleague.domain.Match;
import com.divami.familyleague.domain.Season;
import com.divami.familyleague.domain.type.EmailEventType;
import com.divami.familyleague.exception.ResourceNotFoundException;
import com.divami.familyleague.repository.EmailLogRepository;
import com.divami.familyleague.repository.EmailTemplateRepository;
import com.divami.familyleague.repository.UserRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationServiceImpl implements NotificationService {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{(\\w+)}}");

    private final EmailLogRepository emailLogRepository;
    private final EmailTemplateRepository templateRepository;
    private final UserRepository userRepository;
    // Self-contained: params are simple string/number maps, no Spring-managed ObjectMapper needed.
    private final ObjectMapper objectMapper = new ObjectMapper();

    public NotificationServiceImpl(EmailLogRepository emailLogRepository,
                                   EmailTemplateRepository templateRepository,
                                   UserRepository userRepository) {
        this.emailLogRepository = emailLogRepository;
        this.templateRepository = templateRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public void notifyResultPublished(Match match) {
        EmailTemplate template = template("RESULT_ALERT");
        Map<String, Object> params = Map.of(
                "matchId", match.getId(),
                "homeTeam", match.getHomeSeasonTeam().getDisplayName(),
                "awayTeam", match.getAwaySeasonTeam().getDisplayName());
        enqueueForAdmins(EmailEventType.RESULT_ALERT, template, params);
    }

    @Override
    @Transactional
    public void notifyLeaderboardReady(Season season) {
        EmailTemplate template = template("LEADERBOARD_READY");
        Map<String, Object> params = Map.of("seasonName", season.getName());
        enqueueForAdmins(EmailEventType.LEADERBOARD_READY, template, params);
    }

    @Override
    @Transactional
    public int enqueueBulk(List<UUID> userIds, EmailEventType eventType, String subject, String message) {
        EmailTemplate template = template("BULK");
        Map<String, Object> params = Map.of("subject", subject, "message", message);
        String json = toJson(params);
        for (UUID userId : userIds) {
            emailLogRepository.save(newLog(userId, eventType, template, json));
        }
        return userIds.size();
    }

    @Override
    public RenderedEmail render(EmailLog log) {
        Map<String, Object> params = fromJson(log.getParams());
        String subject = fill(log.getTemplate().getSubjectTemplate(), params);
        String body = fill(log.getTemplate().getBodyTemplate(), params);
        return new RenderedEmail(log.getToUser().getEmail(), subject, body);
    }

    private void enqueueForAdmins(EmailEventType eventType, EmailTemplate template, Map<String, Object> params) {
        String json = toJson(params);
        for (UUID adminId : userRepository.findAdminUserIds()) {
            emailLogRepository.save(newLog(adminId, eventType, template, json));
        }
    }

    private EmailLog newLog(UUID userId, EmailEventType eventType, EmailTemplate template, String paramsJson) {
        EmailLog log = new EmailLog();
        log.setToUser(userRepository.getReferenceById(userId));
        log.setEventType(eventType);
        log.setTemplate(template);
        log.setParams(paramsJson);
        log.setScheduledAt(OffsetDateTime.now());  // due immediately; reminder rows are enqueued set-based elsewhere
        return log;
    }

    private EmailTemplate template(String code) {
        return templateRepository.findByCodeAndDeletedFalse(code)
                .orElseThrow(() -> new ResourceNotFoundException("Missing email template: " + code));
    }

    /** Replace {{key}} tokens; unknown keys render as empty. */
    private String fill(String template, Map<String, Object> params) {
        Matcher m = PLACEHOLDER.matcher(template);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            Object value = params.get(m.group(1));
            m.appendReplacement(out, Matcher.quoteReplacement(value == null ? "" : value.toString()));
        }
        m.appendTail(out);
        return out.toString();
    }

    private String toJson(Map<String, Object> params) {
        try {
            return objectMapper.writeValueAsString(params);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialize email params", e);
        }
    }

    private Map<String, Object> fromJson(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new IllegalStateException("Failed to parse email params", e);
        }
    }
}
