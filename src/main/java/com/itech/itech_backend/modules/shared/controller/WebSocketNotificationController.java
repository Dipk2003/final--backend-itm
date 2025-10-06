package com.itech.itech_backend.modules.shared.controller;

import com.itech.itech_backend.modules.shared.model.Notification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

/**
 * WebSocket controller for handling real-time notifications
 */
@Controller
@RequiredArgsConstructor
@Slf4j
public class WebSocketNotificationController {

    private final SimpMessagingTemplate messagingTemplate;

    /**
     * Send notification to specific user
     */
    public void sendNotificationToUser(String username, Notification notification) {
        try {
            log.info("📤 Sending WebSocket notification to user: {} - {}", username, notification.getTitle());
            messagingTemplate.convertAndSendToUser(
                username, 
                "/queue/notifications", 
                notification
            );
        } catch (Exception e) {
            log.error("❌ Failed to send WebSocket notification to user {}: {}", username, e.getMessage(), e);
        }
    }

    /**
     * Handle WebSocket connection test messages
     */
    @MessageMapping("/test")
    public void handleTestMessage(@Payload String message, SimpMessageHeaderAccessor headerAccessor) {
        String username = headerAccessor.getUser().getName();
        log.info("📨 Received WebSocket test message from {}: {}", username, message);
        
        // Send test response back to user
        messagingTemplate.convertAndSendToUser(
            username, 
            "/queue/notifications", 
            "Test message received: " + message
        );
    }

    /**
     * Send notification to all users (broadcast)
     */
    public void broadcastNotification(Object notification) {
        try {
            log.info("📢 Broadcasting notification to all users");
            messagingTemplate.convertAndSend("/topic/notifications", notification);
        } catch (Exception e) {
            log.error("❌ Failed to broadcast notification: {}", e.getMessage(), e);
        }
    }
}