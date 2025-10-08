package com.itech.itech_backend.modules.shared.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class RealTimeNotificationService {

    private final SimpMessagingTemplate messagingTemplate;
    private final ObjectMapper objectMapper;

    /**
     * Send notification to specific user
     */
    public void sendToUser(String userEmail, String notificationType, String title, String message, Object data) {
        try {
            log.info("📨 Sending {} notification to user: {}", notificationType, userEmail);

            Map<String, Object> notification = createNotification(notificationType, title, message, data);
            
            String destination = "/topic/user/" + userEmail;
            messagingTemplate.convertAndSend(destination, notification);
            
            log.info("✅ Notification sent to: {}", userEmail);

        } catch (Exception e) {
            log.error("❌ Error sending notification to {}: {}", userEmail, e.getMessage(), e);
        }
    }

    /**
     * Send notification to all users with specific role
     */
    public void sendToRole(String role, String notificationType, String title, String message, Object data) {
        try {
            log.info("📢 Broadcasting {} notification to role: {}", notificationType, role);

            Map<String, Object> notification = createNotification(notificationType, title, message, data);
            
            String destination = "/topic/role/" + role.toLowerCase();
            messagingTemplate.convertAndSend(destination, notification);
            
            log.info("✅ Notification broadcasted to role: {}", role);

        } catch (Exception e) {
            log.error("❌ Error broadcasting to role {}: {}", role, e.getMessage(), e);
        }
    }

    /**
     * Send notification to all dashboard users
     */
    public void sendToAllDashboards(String notificationType, String title, String message, Object data) {
        try {
            log.info("📡 Broadcasting {} notification to all dashboards", notificationType);

            Map<String, Object> notification = createNotification(notificationType, title, message, data);
            
            messagingTemplate.convertAndSend("/topic/general", notification);
            
            log.info("✅ Notification broadcasted to all dashboards");

        } catch (Exception e) {
            log.error("❌ Error broadcasting to all dashboards: {}", e.getMessage(), e);
        }
    }

    // ================================
    // SELLER NOTIFICATIONS
    // ================================

    /**
     * New lead received notification
     */
    public void notifyNewLead(String vendorEmail, String buyerName, String productName, Long leadId) {
        Map<String, Object> data = Map.of(
            "leadId", leadId,
            "buyerName", buyerName,
            "productName", productName,
            "action", "view_lead"
        );

        sendToUser(vendorEmail, "NEW_LEAD", "New Lead Received!", 
            buyerName + " is interested in your product: " + productName, data);
    }

    /**
     * Plan expiry warning notification
     */
    public void notifyPlanExpiry(String vendorEmail, String planName, int daysLeft) {
        Map<String, Object> data = Map.of(
            "planName", planName,
            "daysLeft", daysLeft,
            "action", "renew_plan"
        );

        sendToUser(vendorEmail, "PLAN_EXPIRY", "Plan Expiring Soon!", 
            "Your " + planName + " plan expires in " + daysLeft + " days", data);
    }

    /**
     * Product limit reached notification
     */
    public void notifyProductLimitReached(String vendorEmail, String planName, int maxProducts) {
        Map<String, Object> data = Map.of(
            "planName", planName,
            "maxProducts", maxProducts,
            "action", "upgrade_plan"
        );

        sendToUser(vendorEmail, "PRODUCT_LIMIT", "Product Limit Reached!", 
            "You've reached your plan limit of " + maxProducts + " products. Upgrade to list more!", data);
    }

    /**
     * Order received notification
     */
    public void notifyOrderReceived(String vendorEmail, String buyerName, String orderNumber, String amount) {
        Map<String, Object> data = Map.of(
            "orderNumber", orderNumber,
            "buyerName", buyerName,
            "amount", amount,
            "action", "view_order"
        );

        sendToUser(vendorEmail, "NEW_ORDER", "New Order Received!", 
            "New order #" + orderNumber + " from " + buyerName + " for ₹" + amount, data);
    }

    // ================================
    // BUYER NOTIFICATIONS
    // ================================

    /**
     * Order status update notification
     */
    public void notifyOrderStatusUpdate(String buyerEmail, String orderNumber, String status, String message) {
        Map<String, Object> data = Map.of(
            "orderNumber", orderNumber,
            "status", status,
            "action", "track_order"
        );

        sendToUser(buyerEmail, "ORDER_UPDATE", "Order Status Updated", 
            "Your order #" + orderNumber + " is now " + status + ". " + message, data);
    }

    /**
     * New product recommendation notification
     */
    public void notifyProductRecommendation(String buyerEmail, String productName, String vendorName, String price) {
        Map<String, Object> data = Map.of(
            "productName", productName,
            "vendorName", vendorName,
            "price", price,
            "action", "view_product"
        );

        sendToUser(buyerEmail, "PRODUCT_RECOMMENDATION", "New Product Recommendation", 
            "Check out " + productName + " from " + vendorName + " - ₹" + price, data);
    }

    /**
     * Quote received notification
     */
    public void notifyQuoteReceived(String buyerEmail, String vendorName, String productName, String quoteAmount) {
        Map<String, Object> data = Map.of(
            "vendorName", vendorName,
            "productName", productName,
            "quoteAmount", quoteAmount,
            "action", "view_quote"
        );

        sendToUser(buyerEmail, "QUOTE_RECEIVED", "New Quote Received", 
            vendorName + " sent you a quote for " + productName + " - ₹" + quoteAmount, data);
    }

    // ================================
    // ADMIN NOTIFICATIONS
    // ================================

    /**
     * New vendor registration notification
     */
    public void notifyNewVendorRegistration(String vendorName, String email, Long vendorId) {
        Map<String, Object> data = Map.of(
            "vendorId", vendorId,
            "vendorName", vendorName,
            "email", email,
            "action", "approve_vendor"
        );

        sendToRole("ADMIN", "NEW_VENDOR_REGISTRATION", "New Vendor Registration", 
            vendorName + " has registered as a vendor", data);
    }

    /**
     * Employee application notification
     */
    public void notifyEmployeeApplication(String applicantName, String position, Long applicationId) {
        Map<String, Object> data = Map.of(
            "applicationId", applicationId,
            "applicantName", applicantName,
            "position", position,
            "action", "review_application"
        );

        sendToRole("ADMIN", "EMPLOYEE_APPLICATION", "New Employee Application", 
            applicantName + " applied for " + position + " position", data);
    }

    /**
     * System alert notification
     */
    public void notifySystemAlert(String alertType, String message, String severity) {
        Map<String, Object> data = Map.of(
            "alertType", alertType,
            "severity", severity,
            "action", "view_system_logs"
        );

        sendToRole("ADMIN", "SYSTEM_ALERT", alertType + " Alert", message, data);
    }

    // ================================
    // SUPPORT NOTIFICATIONS
    // ================================

    /**
     * New support ticket notification
     */
    public void notifyNewSupportTicket(String ticketNumber, String customerName, String subject, String priority) {
        Map<String, Object> data = Map.of(
            "ticketNumber", ticketNumber,
            "customerName", customerName,
            "subject", subject,
            "priority", priority,
            "action", "view_ticket"
        );

        sendToRole("SUPPORT", "NEW_SUPPORT_TICKET", "New Support Ticket", 
            "Ticket #" + ticketNumber + " from " + customerName + " - " + subject, data);
    }

    /**
     * Support ticket update notification
     */
    public void notifyTicketUpdate(String userEmail, String ticketNumber, String status, String message) {
        Map<String, Object> data = Map.of(
            "ticketNumber", ticketNumber,
            "status", status,
            "action", "view_ticket"
        );

        sendToUser(userEmail, "TICKET_UPDATE", "Support Ticket Updated", 
            "Your ticket #" + ticketNumber + " status changed to " + status, data);
    }

    // ================================
    // EMPLOYEE NOTIFICATIONS
    // ================================

    /**
     * Data entry task assignment notification
     */
    public void notifyDataEntryTask(String employeeEmail, String taskType, String description, Long taskId) {
        Map<String, Object> data = Map.of(
            "taskId", taskId,
            "taskType", taskType,
            "description", description,
            "action", "complete_task"
        );

        sendToUser(employeeEmail, "DATA_ENTRY_TASK", "New Task Assigned", 
            "New " + taskType + " task assigned: " + description, data);
    }

    /**
     * Category approval notification
     */
    public void notifyCategoryApproval(String employeeEmail, String categoryName, String status) {
        Map<String, Object> data = Map.of(
            "categoryName", categoryName,
            "status", status,
            "action", "view_categories"
        );

        sendToUser(employeeEmail, "CATEGORY_APPROVAL", "Category " + status, 
            "Your category '" + categoryName + "' has been " + status.toLowerCase(), data);
    }

    // ================================
    // GENERAL DASHBOARD NOTIFICATIONS
    // ================================

    /**
     * System maintenance notification
     */
    public void notifySystemMaintenance(String startTime, String endTime, String message) {
        Map<String, Object> data = Map.of(
            "startTime", startTime,
            "endTime", endTime,
            "maintenanceType", "SCHEDULED"
        );

        sendToAllDashboards("SYSTEM_MAINTENANCE", "Scheduled Maintenance", 
            "System maintenance from " + startTime + " to " + endTime + ". " + message, data);
    }

    /**
     * Platform announcement notification
     */
    public void notifyPlatformAnnouncement(String title, String message, String category) {
        Map<String, Object> data = Map.of(
            "category", category,
            "action", "view_announcement"
        );

        sendToAllDashboards("PLATFORM_ANNOUNCEMENT", title, message, data);
    }

    /**
     * New feature launch notification
     */
    public void notifyFeatureLaunch(String featureName, String description, String releaseNotes) {
        Map<String, Object> data = Map.of(
            "featureName", featureName,
            "description", description,
            "releaseNotes", releaseNotes,
            "action", "explore_feature"
        );

        sendToAllDashboards("FEATURE_LAUNCH", "New Feature: " + featureName, description, data);
    }

    // ================================
    // HELPER METHODS
    // ================================

    private Map<String, Object> createNotification(String type, String title, String message, Object data) {
        Map<String, Object> notification = new HashMap<>();
        notification.put("id", generateNotificationId());
        notification.put("type", type);
        notification.put("title", title);
        notification.put("message", message);
        notification.put("timestamp", LocalDateTime.now().toString());
        notification.put("read", false);
        notification.put("data", data);
        
        return notification;
    }

    private String generateNotificationId() {
        return "notif_" + System.currentTimeMillis() + "_" + Math.random();
    }

    /**
     * Send typing indicator for chat
     */
    public void sendTypingIndicator(String chatRoomId, String userName, boolean isTyping) {
        Map<String, Object> typingData = Map.of(
            "userName", userName,
            "isTyping", isTyping,
            "timestamp", LocalDateTime.now().toString()
        );

        messagingTemplate.convertAndSend("/topic/chat/" + chatRoomId + "/typing", typingData);
    }

    /**
     * Send live chat message notification
     */
    public void sendChatMessage(String chatRoomId, String senderName, String message, String senderType) {
        Map<String, Object> messageData = Map.of(
            "senderName", senderName,
            "senderType", senderType,
            "message", message,
            "timestamp", LocalDateTime.now().toString()
        );

        messagingTemplate.convertAndSend("/topic/chat/" + chatRoomId, messageData);
    }

    /**
     * Send dashboard count updates
     */
    public void sendDashboardCountUpdate(String userEmail, String countType, int newCount) {
        Map<String, Object> countData = Map.of(
            "countType", countType,
            "newCount", newCount,
            "timestamp", LocalDateTime.now().toString()
        );

        sendToUser(userEmail, "COUNT_UPDATE", "Dashboard Update", 
            countType + " count updated to " + newCount, countData);
    }
}