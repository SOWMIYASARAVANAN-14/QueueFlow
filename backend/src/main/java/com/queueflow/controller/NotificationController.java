package com.queueflow.controller;

import com.queueflow.dto.NotificationDtos.NotificationResponse;
import com.queueflow.dto.NotificationDtos.UnreadCountResponse;
import com.queueflow.dto.PageResponse;
import com.queueflow.security.CurrentUserService;
import com.queueflow.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Notifications", description = "In-app notification feed and read state management")
public class NotificationController {

    private final NotificationService notificationService;
    private final CurrentUserService currentUser;

    public NotificationController(NotificationService notificationService, CurrentUserService currentUser) {
        this.notificationService = notificationService;
        this.currentUser = currentUser;
    }

    @GetMapping
    @Operation(summary = "List notifications for the authenticated user")
    public PageResponse<NotificationResponse> list(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return notificationService.listForUser(currentUser.requireCurrentUser(), page, size);
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Get unread notification count")
    public UnreadCountResponse unreadCount() {
        return new UnreadCountResponse(notificationService.unreadCount(currentUser.requireCurrentUser()));
    }

    @PatchMapping("/{id}/read")
    @Operation(summary = "Mark a notification as read")
    public NotificationResponse markRead(@PathVariable Long id) {
        return notificationService.markRead(id, currentUser.requireCurrentUser());
    }

    @PostMapping("/read-all")
    @Operation(summary = "Mark all notifications as read")
    public Map<String, Integer> markAllRead() {
        int updated = notificationService.markAllRead(currentUser.requireCurrentUser());
        return Map.of("updated", updated);
    }
}
