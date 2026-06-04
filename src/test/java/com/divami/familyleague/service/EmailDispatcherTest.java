package com.divami.familyleague.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.divami.familyleague.domain.EmailLog;
import com.divami.familyleague.domain.type.EmailStatus;
import com.divami.familyleague.repository.EmailLogRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EmailDispatcherTest {

    @Mock EmailLogRepository emailLogRepository;
    @Mock NotificationService notificationService;
    @Mock EmailSender emailSender;

    private EmailDispatcher dispatcher() {
        return new EmailDispatcher(emailLogRepository, notificationService, emailSender, 100);
    }

    @Test
    void dispatch_emptyQueue_doesNothing() {
        when(emailLogRepository.claimDue(100)).thenReturn(List.of());
        dispatcher().dispatch();
        verify(emailSender, never()).send(anyString(), anyString(), anyString());
    }

    @Test
    void dispatch_sendsAndMarksSent() {
        EmailLog row = new EmailLog();
        row.setStatus(EmailStatus.PENDING);
        when(emailLogRepository.claimDue(100)).thenReturn(List.of(row));
        when(notificationService.render(row)).thenReturn(new RenderedEmail("a@ex.com", "S", "B"));

        dispatcher().dispatch();

        verify(emailSender).send("a@ex.com", "S", "B");
        assertThat(row.getStatus()).isEqualTo(EmailStatus.SENT);
        assertThat(row.getSentAt()).isNotNull();
    }

    @Test
    void dispatch_sendFailure_marksFailed_withoutSinkingBatch() {
        EmailLog bad = new EmailLog();
        EmailLog good = new EmailLog();
        when(emailLogRepository.claimDue(100)).thenReturn(List.of(bad, good));
        when(notificationService.render(any())).thenReturn(new RenderedEmail("x@ex.com", "S", "B"));
        doThrow(new RuntimeException("smtp down")).doNothing()
                .when(emailSender).send(anyString(), anyString(), anyString());

        dispatcher().dispatch();

        assertThat(bad.getStatus()).isEqualTo(EmailStatus.FAILED);
        assertThat(good.getStatus()).isEqualTo(EmailStatus.SENT);
    }
}
