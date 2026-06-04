package com.divami.familyleague.web;

import com.divami.familyleague.service.NotificationService;
import com.divami.familyleague.web.dto.BulkNotificationRequest;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Admin bulk communication. Rows are queued; the dispatcher delivers them on its schedule. */
@RestController
@RequestMapping("/api/v1/admin/notifications")
@PreAuthorize("hasRole('ADMIN')")
public class AdminNotificationController {

    private final NotificationService notificationService;

    public AdminNotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @PostMapping("/bulk")
    public Map<String, Integer> bulk(@Valid @RequestBody BulkNotificationRequest request) {
        int queued = notificationService.enqueueBulk(
                request.userIds(), request.eventType(), request.subject(), request.message());
        return Map.of("queued", queued);
    }
}
