package com.divami.familyleague.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.divami.familyleague.domain.EmailLog;
import com.divami.familyleague.domain.EmailTemplate;
import com.divami.familyleague.domain.Match;
import com.divami.familyleague.domain.Season;
import com.divami.familyleague.domain.SeasonTeam;
import com.divami.familyleague.domain.User;
import com.divami.familyleague.domain.type.EmailEventType;
import com.divami.familyleague.exception.ResourceNotFoundException;
import com.divami.familyleague.repository.EmailLogRepository;
import com.divami.familyleague.repository.EmailTemplateRepository;
import com.divami.familyleague.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock EmailLogRepository emailLogRepository;
    @Mock EmailTemplateRepository templateRepository;
    @Mock UserRepository userRepository;

    private NotificationServiceImpl service() {
        return new NotificationServiceImpl(emailLogRepository, templateRepository, userRepository);
    }

    private EmailTemplate template(String code) {
        EmailTemplate t = new EmailTemplate();
        t.setId(1);
        t.setCode(code);
        t.setSubjectTemplate("Subject");
        t.setBodyTemplate("Body");
        return t;
    }

    private Match match() {
        SeasonTeam home = new SeasonTeam();
        home.setDisplayName("Home");
        SeasonTeam away = new SeasonTeam();
        away.setDisplayName("Away");
        Match m = new Match();
        m.setId(1L);
        m.setHomeSeasonTeam(home);
        m.setAwaySeasonTeam(away);
        return m;
    }

    @Test
    void notifyResultPublished_enqueuesOneRowPerAdmin() {
        when(templateRepository.findByCodeAndDeletedFalse("RESULT_ALERT")).thenReturn(Optional.of(template("RESULT_ALERT")));
        when(userRepository.findAdminUserIds()).thenReturn(List.of(UUID.randomUUID(), UUID.randomUUID()));
        when(userRepository.getReferenceById(any())).thenReturn(new User());

        service().notifyResultPublished(match());

        verify(emailLogRepository, times(2)).save(any(EmailLog.class));
    }

    @Test
    void notifyLeaderboardReady_enqueuesForAdmins() {
        Season season = new Season();
        season.setName("2026");
        when(templateRepository.findByCodeAndDeletedFalse("LEADERBOARD_READY")).thenReturn(Optional.of(template("LEADERBOARD_READY")));
        when(userRepository.findAdminUserIds()).thenReturn(List.of(UUID.randomUUID()));
        when(userRepository.getReferenceById(any())).thenReturn(new User());

        service().notifyLeaderboardReady(season);

        verify(emailLogRepository, times(1)).save(any(EmailLog.class));
    }

    @Test
    void enqueueBulk_returnsCount_andSavesPerRecipient() {
        when(templateRepository.findByCodeAndDeletedFalse("BULK")).thenReturn(Optional.of(template("BULK")));
        when(userRepository.getReferenceById(any())).thenReturn(new User());
        List<UUID> recipients = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());

        int count = service().enqueueBulk(recipients, EmailEventType.BULK, "Hi", "msg");

        assertThat(count).isEqualTo(3);
        verify(emailLogRepository, times(3)).save(any(EmailLog.class));
    }

    @Test
    void missingTemplate_throws() {
        when(templateRepository.findByCodeAndDeletedFalse("RESULT_ALERT")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().notifyResultPublished(match()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void render_fillsPlaceholders_unknownKeyBecomesEmpty() {
        EmailTemplate t = new EmailTemplate();
        t.setSubjectTemplate("Hi {{name}}");
        t.setBodyTemplate("Welcome {{name}} to {{league}}");
        User user = new User();
        user.setEmail("alice@ex.com");
        EmailLog row = new EmailLog();
        row.setTemplate(t);
        row.setToUser(user);
        row.setParams("{\"name\":\"Alice\"}");

        RenderedEmail rendered = service().render(row);

        assertThat(rendered.toEmail()).isEqualTo("alice@ex.com");
        assertThat(rendered.subject()).isEqualTo("Hi Alice");
        assertThat(rendered.body()).isEqualTo("Welcome Alice to "); // {{league}} unknown -> empty
    }

    @Test
    void render_nullParams_treatedAsEmpty() {
        EmailTemplate t = new EmailTemplate();
        t.setSubjectTemplate("Static");
        t.setBodyTemplate("No tokens");
        User user = new User();
        user.setEmail("bob@ex.com");
        EmailLog row = new EmailLog();
        row.setTemplate(t);
        row.setToUser(user);
        row.setParams(null);

        RenderedEmail rendered = service().render(row);

        assertThat(rendered.subject()).isEqualTo("Static");
        assertThat(rendered.body()).isEqualTo("No tokens");
    }
}
