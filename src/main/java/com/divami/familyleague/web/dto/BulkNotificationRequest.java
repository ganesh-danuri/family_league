package com.divami.familyleague.web.dto;

import com.divami.familyleague.domain.type.EmailEventType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

/** Admin bulk messaging (vision 102): chosen recipients + event type + custom subject/message. */
public record BulkNotificationRequest(
        @NotEmpty List<UUID> userIds,
        @NotNull EmailEventType eventType,
        @NotBlank String subject,
        @NotBlank String message) {
}
