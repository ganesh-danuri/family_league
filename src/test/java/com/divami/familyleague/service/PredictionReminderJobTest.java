package com.divami.familyleague.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.divami.familyleague.domain.EmailTemplate;
import com.divami.familyleague.repository.EmailLogRepository;
import com.divami.familyleague.repository.EmailTemplateRepository;
import com.divami.familyleague.repository.MatchRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PredictionReminderJobTest {

    @Mock MatchRepository matchRepository;
    @Mock EmailLogRepository emailLogRepository;
    @Mock EmailTemplateRepository templateRepository;

    private PredictionReminderJob job() {
        return new PredictionReminderJob(matchRepository, emailLogRepository, templateRepository, 3);
    }

    private EmailTemplate reminderTemplate() {
        EmailTemplate t = new EmailTemplate();
        t.setId(5);
        t.setCode("PREDICTION_REMINDER");
        return t;
    }

    @Test
    void scan_noMatchesClosingSoon_doesNothing() {
        when(matchRepository.findIdsLockingBetween(any(), any())).thenReturn(List.of());
        job().scan();
        verify(emailLogRepository, never()).enqueuePredictionReminders(any(), any());
    }

    @Test
    void scan_enqueuesRemindersPerMatch() {
        when(matchRepository.findIdsLockingBetween(any(), any())).thenReturn(List.of(1L, 2L));
        when(templateRepository.findByCodeAndDeletedFalse("PREDICTION_REMINDER"))
                .thenReturn(Optional.of(reminderTemplate()));
        when(emailLogRepository.enqueuePredictionReminders(any(), eq(5))).thenReturn(3);

        job().scan();

        verify(emailLogRepository).enqueuePredictionReminders(1L, 5);
        verify(emailLogRepository).enqueuePredictionReminders(2L, 5);
    }

    @Test
    void scan_missingTemplate_throws() {
        when(matchRepository.findIdsLockingBetween(any(), any())).thenReturn(List.of(1L));
        when(templateRepository.findByCodeAndDeletedFalse("PREDICTION_REMINDER")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> job().scan()).isInstanceOf(IllegalStateException.class);
    }
}
