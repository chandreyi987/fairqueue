package com.fairqueue.notification.api;

import java.time.Instant;
import java.util.UUID;
import com.fairqueue.identity.infrastructure.UserEntity;
import com.fairqueue.notification.application.NotificationService;
import com.fairqueue.notification.infrastructure.NotificationEntity;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/organizations/{organizationId}/notifications")
public class NotificationController {
    private final NotificationService service;
    public NotificationController(NotificationService service) { this.service = service; }
    @GetMapping public Page<NotificationView> list(@PathVariable UUID organizationId, @AuthenticationPrincipal UserEntity user,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "25") int size) {
        return service.list(organizationId, user, page, size).map(NotificationView::from);
    }
    @PostMapping("/{notificationId}/read")
    public NotificationView markRead(@PathVariable UUID organizationId, @PathVariable UUID notificationId,
            @AuthenticationPrincipal UserEntity user) { return NotificationView.from(service.markRead(organizationId, notificationId, user)); }
    public record NotificationView(UUID id, String type, String title, String message, UUID relatedId,
                                   Instant createdAt, Instant readAt) {
        static NotificationView from(NotificationEntity notification) { return new NotificationView(notification.getId(), notification.getType(), notification.getTitle(), notification.getMessage(), notification.getRelatedId(), notification.getCreatedAt(), notification.getReadAt()); }
    }
}
