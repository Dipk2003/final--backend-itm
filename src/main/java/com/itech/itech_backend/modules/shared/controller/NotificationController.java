package com.itech.itech_backend.modules.shared.controller;

import com.itech.itech_backend.modules.shared.model.Notification;
import com.itech.itech_backend.modules.shared.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = {"http://localhost:3000", "http://127.0.0.1:3000"})
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public ResponseEntity<Map<String, Object>> getNotifications(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "false") boolean unreadOnly
    ) {
        try {
            log.info("📧 Getting notifications for user: {}", 
                authentication != null ? authentication.getName() : "anonymous");

            if (authentication == null) {
                // Return empty list for unauthenticated users instead of error
                Map<String, Object> response = new HashMap<>();
                response.put("notifications", List.of());
                response.put("totalUnread", 0);
                response.put("hasMore", false);
                response.put("success", true);
                return ResponseEntity.ok(response);
            }

            String username = authentication.getName();
            Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
            
            Page<Notification> notifications;
            if (unreadOnly) {
                notifications = notificationService.getUnreadNotifications(username, pageable);
            } else {
                notifications = notificationService.getUserNotifications(username, pageable);
            }

            long unreadCount = notificationService.getUnreadCount(username);

            Map<String, Object> response = new HashMap<>();
            response.put("notifications", notifications.getContent());
            response.put("totalUnread", unreadCount);
            response.put("hasMore", notifications.hasNext());
            response.put("totalPages", notifications.getTotalPages());
            response.put("currentPage", page);
            response.put("success", true);

            log.info("✅ Retrieved {} notifications for user {}", notifications.getContent().size(), username);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting notifications: {}", e.getMessage(), e);
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("notifications", List.of());
            errorResponse.put("totalUnread", 0);
            errorResponse.put("hasMore", false);
            errorResponse.put("success", false);
            errorResponse.put("error", "Failed to load notifications");
            return ResponseEntity.ok(errorResponse); // Return 200 with error flag instead of 500
        }
    }

    @PostMapping("/{id}/mark-read")
    public ResponseEntity<Map<String, Object>> markAsRead(
            @PathVariable Long id,
            Authentication authentication
    ) {
        try {
            if (authentication == null) {
                return ResponseEntity.ok(Map.of("success", false, "error", "Authentication required"));
            }

            String username = authentication.getName();
            notificationService.markAsRead(id, username);
            
            log.info("✅ Marked notification {} as read for user {}", id, username);
            return ResponseEntity.ok(Map.of("success", true, "message", "Notification marked as read"));

        } catch (Exception e) {
            log.error("❌ Error marking notification as read: {}", e.getMessage(), e);
            return ResponseEntity.ok(Map.of("success", false, "error", "Failed to mark notification as read"));
        }
    }

    @PostMapping("/mark-all-read")
    public ResponseEntity<Map<String, Object>> markAllAsRead(Authentication authentication) {
        try {
            if (authentication == null) {
                return ResponseEntity.ok(Map.of("success", false, "error", "Authentication required"));
            }

            String username = authentication.getName();
            notificationService.markAllAsRead(username);
            
            log.info("✅ Marked all notifications as read for user {}", username);
            return ResponseEntity.ok(Map.of("success", true, "message", "All notifications marked as read"));

        } catch (Exception e) {
            log.error("❌ Error marking all notifications as read: {}", e.getMessage(), e);
            return ResponseEntity.ok(Map.of("success", false, "error", "Failed to mark all notifications as read"));
        }
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Object>> getUnreadCount(Authentication authentication) {
        try {
            if (authentication == null) {
                return ResponseEntity.ok(Map.of("count", 0, "success", true));
            }

            String username = authentication.getName();
            long count = notificationService.getUnreadCount(username);
            
            return ResponseEntity.ok(Map.of("count", count, "success", true));

        } catch (Exception e) {
            log.error("❌ Error getting unread count: {}", e.getMessage(), e);
            return ResponseEntity.ok(Map.of("count", 0, "success", false, "error", "Failed to get unread count"));
        }
    }

    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> getNotificationSummary(Authentication authentication) {
        try {
            if (authentication == null) {
                return ResponseEntity.ok(Map.of(
                    "totalUnread", 0,
                    "totalCount", 0,
                    "unreadByType", Map.of(),
                    "success", true
                ));
            }

            String username = authentication.getName();
            long unreadCount = notificationService.getUnreadCount(username);
            
            Map<String, Object> summary = new HashMap<>();
            summary.put("totalUnread", unreadCount);
            summary.put("totalCount", unreadCount); // For simplicity
            summary.put("unreadByType", Map.of());
            summary.put("success", true);
            summary.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.ok(summary);

        } catch (Exception e) {
            log.error("❌ Error getting notification summary: {}", e.getMessage(), e);
            return ResponseEntity.ok(Map.of(
                "totalUnread", 0,
                "totalCount", 0,
                "unreadByType", Map.of(),
                "success", false,
                "error", "Failed to load notification summary"
            ));
        }
    }

    // Health check endpoint for frontend
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
            "status", "ok",
            "service", "notifications",
            "message", "Notification service is running"
        ));
    }
}
