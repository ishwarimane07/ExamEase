package com.examease.controller;

import com.examease.dto.ProgressDtos.NotificationListResponse;
import com.examease.dto.ProgressDtos.NotificationResponse;
import com.examease.service.NotificationService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public NotificationListResponse list() {
        return notificationService.list();
    }

    @PatchMapping("/{id}/read")
    public NotificationResponse markRead(@PathVariable Long id) {
        return notificationService.markRead(id);
    }

    @PostMapping("/read-all")
    public Map<String, Object> markAllRead() {
        int updated = notificationService.markAllRead();
        return Map.of("message", "All notifications marked as read", "updated", updated);
    }

    @DeleteMapping("/{id}")
    public Map<String, String> delete(@PathVariable Long id) {
        notificationService.delete(id);
        return Map.of("message", "Notification deleted");
    }
}
