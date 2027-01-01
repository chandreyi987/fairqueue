package com.fairqueue.notification.application;

import java.util.UUID;
import com.fairqueue.identity.application.ApiProblem;
import com.fairqueue.identity.infrastructure.UserEntity;
import com.fairqueue.notification.infrastructure.NotificationEntity;
import com.fairqueue.notification.infrastructure.NotificationRepository;
import com.fairqueue.organization.application.OrganizationAccess;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {
    private final NotificationRepository notifications;
    private final OrganizationAccess access;
    public NotificationService(NotificationRepository notifications, OrganizationAccess access) {
        this.notifications = notifications; this.access = access;
    }
    @Transactional
    public NotificationEntity create(UUID organizationId, UUID userId, String type, String title, String message, UUID relatedId) {
        return notifications.save(new NotificationEntity(organizationId, userId, type, title, message, relatedId));
    }
    @Transactional(readOnly = true)
    public Page<NotificationEntity> list(UUID organizationId, UserEntity user, int page, int size) {
        access.requireMember(organizationId, user.getId());
        return notifications.findAllByOrganizationIdAndUserIdOrderByCreatedAtDesc(organizationId, user.getId(),
                PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100), Sort.by("createdAt").descending()));
    }
    @Transactional
    public NotificationEntity markRead(UUID organizationId, UUID notificationId, UserEntity user) {
        access.requireMember(organizationId, user.getId());
        var notification = notifications.findByIdAndOrganizationIdAndUserId(notificationId, organizationId, user.getId())
                .orElseThrow(() -> ApiProblem.notFound("Notification not found."));
        notification.markRead(); return notification;
    }
}
