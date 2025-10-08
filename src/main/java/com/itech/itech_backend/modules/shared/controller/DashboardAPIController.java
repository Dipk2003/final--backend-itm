package com.itech.itech_backend.modules.shared.controller;

import com.itech.itech_backend.modules.analytics.service.AdvancedAnalyticsService;
import com.itech.itech_backend.modules.ai.service.ProductRecommendationService;
import com.itech.itech_backend.modules.shared.service.RealTimeNotificationService;
import com.itech.itech_backend.modules.vendor.service.SellerPlanService;
import com.itech.itech_backend.modules.vendor.service.SellerPlanUsageService;
import com.itech.itech_backend.modules.payment.service.EnhancedPaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = {"http://localhost:3000", "http://127.0.0.1:3000"})
public class DashboardAPIController {

    private final AdvancedAnalyticsService analyticsService;
    private final ProductRecommendationService recommendationService;
    private final RealTimeNotificationService notificationService;
    private final SellerPlanService sellerPlanService;
    private final SellerPlanUsageService usageService;
    private final EnhancedPaymentService paymentService;

    // ================================
    // SELLER DASHBOARD APIs
    // ================================

    /**
     * Get complete seller dashboard data
     */
    @GetMapping("/seller")
    @PreAuthorize("hasRole('VENDOR') or hasRole('SELLER')")
    public ResponseEntity<Map<String, Object>> getSellerDashboard(Authentication authentication) {
        try {
            log.info("🏪 Loading seller dashboard for: {}", authentication.getName());

            // Get vendor ID (would come from user service in real implementation)
            Long vendorId = 1L; // TODO: Get actual vendor ID

            Map<String, Object> dashboard = new HashMap<>();

            // Analytics data
            dashboard.put("analytics", analyticsService.getVendorDashboardAnalytics(vendorId));

            // Current plan and usage
            var subscription = sellerPlanService.getActiveSubscriptionByEmail(authentication.getName());
            if (subscription.isPresent()) {
                dashboard.put("currentPlan", Map.of(
                    "plan", subscription.get().getSellerPlan(),
                    "usage", subscription.get().getUsageStats(),
                    "isActive", subscription.get().getIsActive()
                ));
            } else {
                dashboard.put("currentPlan", Map.of(
                    "plan", null,
                    "needsPlan", true,
                    "message", "Please subscribe to a plan to start listing products"
                ));
            }

            // Usage alerts and recommendations
            dashboard.put("usageAlerts", usageService.checkLimitAlerts(authentication.getName()));
            dashboard.put("upgradeRecommendations", usageService.getUpgradeRecommendations(authentication.getName()));

            // Quick actions and stats
            dashboard.put("quickStats", Map.of(
                "totalProducts", 25, // Would come from product service
                "totalOrders", 45,   // Would come from order service
                "totalRevenue", 85000, // Would come from analytics
                "pendingLeads", 8    // Would come from lead service
            ));

            // Notifications (recent)
            dashboard.put("recentNotifications", List.of(
                Map.of("type", "NEW_LEAD", "message", "New lead received for Product A", "time", "2 mins ago"),
                Map.of("type", "ORDER", "message", "New order #12345", "time", "1 hour ago")
            ));

            Map<String, Object> response = createSuccessResponse("Seller dashboard loaded successfully", dashboard);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error loading seller dashboard: {}", e.getMessage(), e);
            return createErrorResponse("Failed to load dashboard: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get seller plan management data
     */
    @GetMapping("/seller/plans")
    @PreAuthorize("hasRole('VENDOR') or hasRole('SELLER')")
    public ResponseEntity<Map<String, Object>> getSellerPlansData(Authentication authentication) {
        try {
            log.info("📋 Loading seller plans data for: {}", authentication.getName());

            Map<String, Object> planData = new HashMap<>();

            // All available plans
            planData.put("availablePlans", sellerPlanService.getAllPlans());

            // Current subscription
            planData.put("currentSubscription", sellerPlanService.getActiveSubscriptionByEmail(authentication.getName()));

            // Usage statistics
            planData.put("usageStats", usageService.getUsageStatistics(authentication.getName()));

            // Plan comparison
            List<Long> planIds = List.of(1L, 2L, 3L); // Sample plan IDs
            planData.put("planComparison", sellerPlanService.getAllPlans()); // Simplified

            Map<String, Object> response = createSuccessResponse("Plans data loaded successfully", planData);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error loading plans data: {}", e.getMessage(), e);
            return createErrorResponse("Failed to load plans data: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ================================
    // BUYER DASHBOARD APIs  
    // ================================

    /**
     * Get complete buyer dashboard data
     */
    @GetMapping("/buyer")
    @PreAuthorize("hasRole('BUYER')")
    public ResponseEntity<Map<String, Object>> getBuyerDashboard(Authentication authentication) {
        try {
            log.info("🛒 Loading buyer dashboard for: {}", authentication.getName());

            // Get buyer ID (would come from user service in real implementation)
            Long buyerId = 1L; // TODO: Get actual buyer ID

            Map<String, Object> dashboard = new HashMap<>();

            // Analytics data
            dashboard.put("analytics", analyticsService.getBuyerDashboardAnalytics(buyerId));

            // Product recommendations
            dashboard.put("recommendations", recommendationService.getPersonalizedRecommendations(buyerId, 10));

            // Quick stats
            dashboard.put("quickStats", Map.of(
                "totalOrders", 15,
                "totalSpent", 45000,
                "wishlistItems", 8,
                "cartItems", 3
            ));

            // Recent activity
            dashboard.put("recentActivity", List.of(
                Map.of("type", "ORDER", "message", "Order #12345 delivered", "time", "1 day ago"),
                Map.of("type", "WISHLIST", "message", "Added Product X to wishlist", "time", "2 days ago")
            ));

            // Trending products
            dashboard.put("trendingProducts", recommendationService.getTrendingRecommendations(6));

            Map<String, Object> response = createSuccessResponse("Buyer dashboard loaded successfully", dashboard);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error loading buyer dashboard: {}", e.getMessage(), e);
            return createErrorResponse("Failed to load dashboard: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ================================
    // ADMIN DASHBOARD APIs
    // ================================

    /**
     * Get complete admin dashboard data
     */
    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('CTO')")
    public ResponseEntity<Map<String, Object>> getAdminDashboard() {
        try {
            log.info("👑 Loading admin dashboard");

            Map<String, Object> dashboard = new HashMap<>();

            // Comprehensive analytics
            dashboard.put("analytics", analyticsService.getAdminDashboardAnalytics());

            // Real-time metrics
            dashboard.put("realTimeMetrics", analyticsService.getRealTimeMetrics());

            // Payment statistics
            dashboard.put("paymentStats", paymentService.getPaymentStatistics());

            // Pending approvals
            dashboard.put("pendingApprovals", Map.of(
                "vendors", 12,         // Would come from vendor service
                "employees", 5,        // Would come from employee service
                "dataEntry", 8,        // Would come from data entry service
                "products", 25         // Would come from product service
            ));

            // System health
            dashboard.put("systemHealth", Map.of(
                "serverStatus", "healthy",
                "databaseStatus", "healthy",
                "paymentGateway", "healthy",
                "emailService", "healthy",
                "smsService", "healthy",
                "lastHealthCheck", System.currentTimeMillis()
            ));

            Map<String, Object> response = createSuccessResponse("Admin dashboard loaded successfully", dashboard);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error loading admin dashboard: {}", e.getMessage(), e);
            return createErrorResponse("Failed to load dashboard: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ================================
    // SUPPORT DASHBOARD APIs
    // ================================

    /**
     * Get complete support dashboard data
     */
    @GetMapping("/support")
    @PreAuthorize("hasRole('SUPPORT')")
    public ResponseEntity<Map<String, Object>> getSupportDashboard() {
        try {
            log.info("🎧 Loading support dashboard");

            Map<String, Object> dashboard = new HashMap<>();

            // Support analytics
            dashboard.put("analytics", analyticsService.getSupportDashboardAnalytics());

            // Live ticket stats
            dashboard.put("liveStats", Map.of(
                "openTickets", 25,
                "inProgressTickets", 15,
                "urgentTickets", 5,
                "myTickets", 8,
                "teamOnline", 12
            ));

            // Recent tickets
            dashboard.put("recentTickets", List.of(
                Map.of("id", "T12345", "subject", "Payment Issue", "priority", "HIGH", "customer", "John Doe", "time", "5 mins ago"),
                Map.of("id", "T12346", "subject", "Login Problem", "priority", "MEDIUM", "customer", "Jane Smith", "time", "15 mins ago")
            ));

            // Team performance
            dashboard.put("teamPerformance", Map.of(
                "averageResponseTime", "2.5 hours",
                "resolutionRate", "85%",
                "customerSatisfaction", "4.2/5",
                "topPerformers", List.of("Agent A", "Agent B")
            ));

            Map<String, Object> response = createSuccessResponse("Support dashboard loaded successfully", dashboard);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error loading support dashboard: {}", e.getMessage(), e);
            return createErrorResponse("Failed to load dashboard: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ================================
    // EMPLOYEE DASHBOARD APIs
    // ================================

    /**
     * Get complete employee dashboard data
     */
    @GetMapping("/employee")
    @PreAuthorize("hasRole('EMPLOYEE') or hasRole('DATA_ENTRY')")
    public ResponseEntity<Map<String, Object>> getEmployeeDashboard(Authentication authentication) {
        try {
            log.info("👥 Loading employee dashboard for: {}", authentication.getName());

            Map<String, Object> dashboard = new HashMap<>();

            // Employee analytics
            dashboard.put("analytics", analyticsService.getEmployeeDashboardAnalytics());

            // Task summary
            dashboard.put("taskSummary", Map.of(
                "tasksCompleted", 45,
                "tasksInProgress", 8,
                "tasksPending", 12,
                "todayTarget", 15,
                "todayCompleted", 8
            ));

            // Work schedule
            dashboard.put("workSchedule", Map.of(
                "shiftStart", "09:00",
                "shiftEnd", "18:00",
                "breakTime", "12:00-13:00",
                "nextBreak", "15:00-15:15"
            ));

            // Recent activities
            dashboard.put("recentActivities", List.of(
                Map.of("type", "CATEGORY_ADDED", "message", "Added Electronics > Smartphones category", "time", "30 mins ago"),
                Map.of("type", "DATA_PROCESSED", "message", "Processed 25 product listings", "time", "2 hours ago")
            ));

            // Team updates
            dashboard.put("teamUpdates", List.of(
                Map.of("message", "New category guidelines published", "time", "1 hour ago"),
                Map.of("message", "Team meeting scheduled for 3 PM", "time", "2 hours ago")
            ));

            Map<String, Object> response = createSuccessResponse("Employee dashboard loaded successfully", dashboard);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error loading employee dashboard: {}", e.getMessage(), e);
            return createErrorResponse("Failed to load dashboard: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ================================
    // COMMON DASHBOARD APIs
    // ================================

    /**
     * Get user notifications
     */
    @GetMapping("/notifications")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> getUserNotifications(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            log.info("🔔 Getting notifications for: {}", authentication.getName());

            // In real implementation, this would fetch from notification repository
            List<Map<String, Object>> notifications = List.of(
                Map.of(
                    "id", "notif_1",
                    "type", "NEW_LEAD",
                    "title", "New Lead Received",
                    "message", "John Doe is interested in your product",
                    "timestamp", System.currentTimeMillis() - 300000, // 5 mins ago
                    "read", false
                ),
                Map.of(
                    "id", "notif_2", 
                    "type", "ORDER_UPDATE",
                    "title", "Order Status Updated",
                    "message", "Order #12345 has been shipped",
                    "timestamp", System.currentTimeMillis() - 3600000, // 1 hour ago
                    "read", true
                )
            );

            Map<String, Object> response = createSuccessResponse("Notifications loaded successfully", Map.of(
                "notifications", notifications,
                "unreadCount", 1,
                "totalCount", notifications.size(),
                "page", page,
                "size", size
            ));
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error loading notifications: {}", e.getMessage(), e);
            return createErrorResponse("Failed to load notifications: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Mark notification as read
     */
    @PutMapping("/notifications/{notificationId}/read")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> markNotificationRead(
            @PathVariable String notificationId,
            Authentication authentication) {
        try {
            log.info("✅ Marking notification {} as read for: {}", notificationId, authentication.getName());

            // In real implementation, update notification status in database

            Map<String, Object> response = createSuccessResponse("Notification marked as read", Map.of(
                "notificationId", notificationId,
                "read", true
            ));
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error marking notification as read: {}", e.getMessage(), e);
            return createErrorResponse("Failed to mark notification: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get user profile for dashboard
     */
    @GetMapping("/profile")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> getDashboardProfile(Authentication authentication) {
        try {
            log.info("👤 Getting dashboard profile for: {}", authentication.getName());

            // In real implementation, get from user service
            Map<String, Object> profile = Map.of(
                "name", "Sample User",
                "email", authentication.getName(),
                "role", authentication.getAuthorities().toString(),
                "profilePicture", "/api/files/profiles/default.jpg",
                "memberSince", "2023-01-01",
                "lastLogin", System.currentTimeMillis(),
                "preferences", Map.of(
                    "theme", "light",
                    "language", "en",
                    "notifications", true
                )
            );

            Map<String, Object> response = createSuccessResponse("Profile loaded successfully", profile);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error loading profile: {}", e.getMessage(), e);
            return createErrorResponse("Failed to load profile: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Send test notification
     */
    @PostMapping("/test-notification")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> sendTestNotification(@RequestBody Map<String, String> request) {
        try {
            String userEmail = request.get("userEmail");
            String message = request.get("message");
            String type = request.getOrDefault("type", "TEST");

            log.info("🧪 Sending test notification to: {}", userEmail);

            notificationService.sendToUser(userEmail, type, "Test Notification", message, Map.of("test", true));

            Map<String, Object> response = createSuccessResponse("Test notification sent", Map.of(
                "recipient", userEmail,
                "type", type,
                "message", message
            ));
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error sending test notification: {}", e.getMessage(), e);
            return createErrorResponse("Failed to send notification: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ================================
    // HELPER METHODS
    // ================================

    private Map<String, Object> createSuccessResponse(String message, Object data) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", message);
        response.put("timestamp", System.currentTimeMillis());
        if (data != null) {
            response.put("data", data);
        }
        return response;
    }

    private ResponseEntity<Map<String, Object>> createErrorResponse(String message, HttpStatus status) {
        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("success", false);
        errorResponse.put("error", message);
        errorResponse.put("timestamp", System.currentTimeMillis());
        return ResponseEntity.status(status).body(errorResponse);
    }
}