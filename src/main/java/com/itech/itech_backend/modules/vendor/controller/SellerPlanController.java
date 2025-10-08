package com.itech.itech_backend.modules.vendor.controller;

import com.itech.itech_backend.modules.vendor.model.SellerPlan;
import com.itech.itech_backend.modules.vendor.model.SellerPlanSubscription;
import com.itech.itech_backend.modules.vendor.service.SellerPlanService;
import com.itech.itech_backend.modules.vendor.service.SellerPlanUsageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/vendor/plans")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = {"http://localhost:3000", "http://127.0.0.1:3000"})
public class SellerPlanController {

    private final SellerPlanService sellerPlanService;
    private final SellerPlanUsageService usageService;

    // ================================
    // PLAN BROWSING & SELECTION
    // ================================

    /**
     * Get all available seller plans
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getAllPlans() {
        try {
            log.info("📋 Getting all available seller plans");

            List<SellerPlan> plans = sellerPlanService.getAllPlans();
            
            Map<String, Object> response = createSuccessResponse("Plans loaded successfully", Map.of(
                "plans", plans,
                "count", plans.size()
            ));
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error loading plans: {}", e.getMessage(), e);
            return createErrorResponse("Failed to load plans: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get plans by category
     */
    @GetMapping("/category/{category}")
    public ResponseEntity<Map<String, Object>> getPlansByCategory(@PathVariable SellerPlan.PlanCategory category) {
        try {
            log.info("📂 Getting plans by category: {}", category);

            List<SellerPlan> plans = sellerPlanService.getPlansByCategory(category);
            
            Map<String, Object> response = createSuccessResponse("Plans loaded successfully", Map.of(
                "plans", plans,
                "category", category,
                "count", plans.size()
            ));
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error loading plans by category: {}", e.getMessage(), e);
            return createErrorResponse("Failed to load plans: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get plan details by ID
     */
    @GetMapping("/{planId}")
    public ResponseEntity<Map<String, Object>> getPlanById(@PathVariable Long planId) {
        try {
            log.info("🔍 Getting plan details for ID: {}", planId);

            SellerPlan plan = sellerPlanService.getPlanById(planId);
            
            Map<String, Object> response = createSuccessResponse("Plan details loaded successfully", plan);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Plan not found: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            log.error("❌ Error loading plan details: {}", e.getMessage(), e);
            return createErrorResponse("Failed to load plan details: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ================================
    // PLAN SUBSCRIPTION MANAGEMENT
    // ================================

    /**
     * Subscribe to a plan
     */
    @PostMapping("/{planId}/subscribe")
    @PreAuthorize("hasRole('VENDOR') or hasRole('SELLER')")
    public ResponseEntity<Map<String, Object>> subscribeToPlan(
            @PathVariable Long planId,
            @RequestParam String paymentMethod,
            Authentication authentication) {
        try {
            log.info("💳 Vendor {} subscribing to plan {}", authentication.getName(), planId);

            // Get vendor ID from authentication (this would be better with proper user service)
            // For now, using mock vendor ID - in real implementation, get from user service
            Long vendorId = 1L; // TODO: Get actual vendor ID from authentication

            SellerPlanSubscription subscription = sellerPlanService.subscribeToPlan(vendorId, planId, paymentMethod);
            
            Map<String, Object> response = createSuccessResponse("Successfully subscribed to plan", subscription);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Subscription error: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("❌ Error subscribing to plan: {}", e.getMessage(), e);
            return createErrorResponse("Failed to subscribe to plan: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get current subscription status
     */
    @GetMapping("/my-subscription")
    @PreAuthorize("hasRole('VENDOR') or hasRole('SELLER')")
    public ResponseEntity<Map<String, Object>> getMySubscription(Authentication authentication) {
        try {
            log.info("📄 Getting subscription for vendor: {}", authentication.getName());

            Optional<SellerPlanSubscription> subscription = sellerPlanService.getActiveSubscriptionByEmail(authentication.getName());
            
            if (subscription.isEmpty()) {
                Map<String, Object> response = createSuccessResponse("No active subscription found", Map.of(
                    "hasSubscription", false,
                    "subscription", null
                ));
                return ResponseEntity.ok(response);
            }

            Map<String, Object> response = createSuccessResponse("Subscription details loaded", Map.of(
                "hasSubscription", true,
                "subscription", subscription.get()
            ));
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error loading subscription: {}", e.getMessage(), e);
            return createErrorResponse("Failed to load subscription: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Check if vendor can perform action based on plan limits
     */
    @GetMapping("/check-limits/{actionType}")
    @PreAuthorize("hasRole('VENDOR') or hasRole('SELLER')")
    public ResponseEntity<Map<String, Object>> checkActionLimits(
            @PathVariable String actionType,
            Authentication authentication) {
        try {
            log.info("🔍 Checking action limits for vendor {}: {}", authentication.getName(), actionType);

            boolean canPerform = sellerPlanService.canPerformAction(authentication.getName(), actionType);
            Optional<SellerPlanSubscription> subscription = sellerPlanService.getActiveSubscriptionByEmail(authentication.getName());
            
            Map<String, Object> response = createSuccessResponse("Limits checked successfully", Map.of(
                "canPerform", canPerform,
                "actionType", actionType,
                "hasActivePlan", subscription.isPresent(),
                "planLimits", subscription.map(sub -> Map.of(
                    "planName", sub.getSellerPlan().getPlanName(),
                    "maxProducts", sub.getSellerPlan().getMaxProducts(),
                    "maxLeadsPerMonth", sub.getSellerPlan().getMaxLeadsPerMonth(),
                    "currentUsage", sub.getUsageStats()
                )).orElse(null)
            ));
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error checking action limits: {}", e.getMessage(), e);
            return createErrorResponse("Failed to check limits: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Upgrade subscription to higher plan
     */
    @PutMapping("/upgrade/{newPlanId}")
    @PreAuthorize("hasRole('VENDOR') or hasRole('SELLER')")
    public ResponseEntity<Map<String, Object>> upgradeSubscription(
            @PathVariable Long newPlanId,
            Authentication authentication) {
        try {
            log.info("⬆️ Vendor {} upgrading to plan {}", authentication.getName(), newPlanId);

            // TODO: Get actual vendor ID from authentication
            Long vendorId = 1L;

            SellerPlanSubscription upgradedSubscription = sellerPlanService.upgradeSubscription(vendorId, newPlanId);
            
            Map<String, Object> response = createSuccessResponse("Plan upgraded successfully", upgradedSubscription);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Upgrade error: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("❌ Error upgrading subscription: {}", e.getMessage(), e);
            return createErrorResponse("Failed to upgrade subscription: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Cancel subscription
     */
    @DeleteMapping("/cancel")
    @PreAuthorize("hasRole('VENDOR') or hasRole('SELLER')")
    public ResponseEntity<Map<String, Object>> cancelSubscription(
            @RequestParam String reason,
            Authentication authentication) {
        try {
            log.info("❌ Vendor {} cancelling subscription", authentication.getName());

            // TODO: Get actual vendor ID from authentication
            Long vendorId = 1L;

            sellerPlanService.cancelSubscription(vendorId, reason);
            
            Map<String, Object> response = createSuccessResponse("Subscription cancelled successfully", Map.of(
                "cancelled", true,
                "reason", reason
            ));
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Cancellation error: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("❌ Error cancelling subscription: {}", e.getMessage(), e);
            return createErrorResponse("Failed to cancel subscription: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ================================
    // ADMIN ENDPOINTS
    // ================================

    /**
     * Create new seller plan (Admin only)
     */
    @PostMapping("/admin/create")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> createPlan(@Valid @RequestBody SellerPlan plan) {
        try {
            log.info("🆕 Admin creating new seller plan: {}", plan.getPlanName());

            SellerPlan createdPlan = sellerPlanService.createPlan(plan);
            
            Map<String, Object> response = createSuccessResponse("Plan created successfully", createdPlan);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Invalid plan data: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("❌ Error creating plan: {}", e.getMessage(), e);
            return createErrorResponse("Failed to create plan: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get subscription statistics (Admin only)
     */
    @GetMapping("/admin/statistics")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> getSubscriptionStatistics() {
        try {
            log.info("📊 Getting subscription statistics");

            Map<String, Object> statistics = sellerPlanService.getSubscriptionStatistics();
            
            Map<String, Object> response = createSuccessResponse("Statistics loaded successfully", statistics);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error loading statistics: {}", e.getMessage(), e);
            return createErrorResponse("Failed to load statistics: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get expiring subscriptions (Admin only)
     */
    @GetMapping("/admin/expiring")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> getExpiringSubscriptions(
            @RequestParam(defaultValue = "7") int days) {
        try {
            log.info("⏰ Getting subscriptions expiring in {} days", days);

            List<SellerPlanSubscription> expiringSubscriptions = sellerPlanService.getExpiringSubscriptions(days);
            
            Map<String, Object> response = createSuccessResponse("Expiring subscriptions loaded", Map.of(
                "subscriptions", expiringSubscriptions,
                "count", expiringSubscriptions.size(),
                "days", days
            ));
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error loading expiring subscriptions: {}", e.getMessage(), e);
            return createErrorResponse("Failed to load expiring subscriptions: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ================================
    // PLAN COMPARISON & RECOMMENDATIONS
    // ================================

    /**
     * Get plan comparison
     */
    @GetMapping("/compare")
    public ResponseEntity<Map<String, Object>> comparePlans(
            @RequestParam List<Long> planIds) {
        try {
            log.info("🔍 Comparing plans: {}", planIds);

            List<SellerPlan> plans = planIds.stream()
                    .map(sellerPlanService::getPlanById)
                    .toList();
            
            Map<String, Object> comparison = Map.of(
                "plans", plans,
                "features", Map.of(
                    "maxProducts", plans.stream().map(SellerPlan::getMaxProducts).toList(),
                    "maxLeads", plans.stream().map(SellerPlan::getMaxLeadsPerMonth).toList(),
                    "prices", plans.stream().map(SellerPlan::getMonthlyPrice).toList(),
                    "analytics", plans.stream().map(SellerPlan::getHasAdvancedAnalytics).toList(),
                    "bulkUpload", plans.stream().map(SellerPlan::getHasBulkUpload).toList(),
                    "prioritySupport", plans.stream().map(SellerPlan::getHasPrioritySupport).toList()
                )
            );
            
            Map<String, Object> response = createSuccessResponse("Plan comparison generated", comparison);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error comparing plans: {}", e.getMessage(), e);
            return createErrorResponse("Failed to compare plans: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get recommended plan for vendor
     */
    @GetMapping("/recommend")
    @PreAuthorize("hasRole('VENDOR') or hasRole('SELLER')")
    public ResponseEntity<Map<String, Object>> getRecommendedPlan(
            @RequestParam(required = false) Integer expectedProducts,
            @RequestParam(required = false) Integer expectedLeads,
            Authentication authentication) {
        try {
            log.info("💡 Getting plan recommendations for vendor: {}", authentication.getName());

            // Get current usage and recommend based on it
            Optional<SellerPlanSubscription> currentSub = sellerPlanService.getActiveSubscriptionByEmail(authentication.getName());
            List<SellerPlan> allPlans = sellerPlanService.getAllPlans();
            
            // Simple recommendation logic - this could be enhanced
            SellerPlan recommendedPlan = allPlans.stream()
                    .filter(plan -> {
                        if (expectedProducts != null && plan.getMaxProducts() != null) {
                            return plan.getMaxProducts() >= expectedProducts;
                        }
                        return true;
                    })
                    .findFirst()
                    .orElse(allPlans.get(0));
            
            Map<String, Object> recommendation = Map.of(
                "recommendedPlan", recommendedPlan,
                "reasons", List.of(
                    "Matches your expected usage",
                    "Good value for money",
                    "Popular among similar businesses"
                ),
                "currentPlan", currentSub.map(sub -> sub.getSellerPlan()).orElse(null),
                "allPlans", allPlans
            );
            
            Map<String, Object> response = createSuccessResponse("Plan recommendation generated", recommendation);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error generating plan recommendation: {}", e.getMessage(), e);
            return createErrorResponse("Failed to generate recommendation: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Helper methods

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

    // ================================
    // USAGE TRACKING ENDPOINTS
    // ================================

    /**
     * Get detailed usage statistics
     */
    @GetMapping("/usage/stats")
    @PreAuthorize("hasRole('VENDOR') or hasRole('SELLER')")
    public ResponseEntity<Map<String, Object>> getUsageStatistics(Authentication authentication) {
        try {
            log.info("📊 Getting detailed usage statistics for vendor: {}", authentication.getName());

            Map<String, Object> stats = usageService.getUsageStatistics(authentication.getName());
            
            Map<String, Object> response = createSuccessResponse("Usage statistics loaded successfully", stats);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error loading usage statistics: {}", e.getMessage(), e);
            return createErrorResponse("Failed to load usage statistics: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get limit alerts for vendor
     */
    @GetMapping("/usage/alerts")
    @PreAuthorize("hasRole('VENDOR') or hasRole('SELLER')")
    public ResponseEntity<Map<String, Object>> getLimitAlerts(Authentication authentication) {
        try {
            log.info("⚠️ Getting limit alerts for vendor: {}", authentication.getName());

            Map<String, Object> alerts = usageService.checkLimitAlerts(authentication.getName());
            
            Map<String, Object> response = createSuccessResponse("Limit alerts loaded successfully", alerts);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error loading limit alerts: {}", e.getMessage(), e);
            return createErrorResponse("Failed to load limit alerts: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get personalized upgrade recommendations
     */
    @GetMapping("/usage/upgrade-recommendations")
    @PreAuthorize("hasRole('VENDOR') or hasRole('SELLER')")
    public ResponseEntity<Map<String, Object>> getUpgradeRecommendations(Authentication authentication) {
        try {
            log.info("💡 Getting upgrade recommendations for vendor: {}", authentication.getName());

            Map<String, Object> recommendations = usageService.getUpgradeRecommendations(authentication.getName());
            
            Map<String, Object> response = createSuccessResponse("Upgrade recommendations generated successfully", recommendations);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error generating upgrade recommendations: {}", e.getMessage(), e);
            return createErrorResponse("Failed to generate recommendations: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Track product listing (called when vendor lists a product)
     */
    @PostMapping("/usage/track/product-listing")
    @PreAuthorize("hasRole('VENDOR') or hasRole('SELLER')")
    public ResponseEntity<Map<String, Object>> trackProductListing(
            @RequestParam(defaultValue = "1") int quantity,
            Authentication authentication) {
        try {
            log.info("📊 Tracking {} product listing(s) for vendor: {}", quantity, authentication.getName());

            usageService.trackProductListing(authentication.getName(), quantity);
            
            Map<String, Object> response = createSuccessResponse("Product listing tracked successfully", Map.of(
                "action", "PRODUCT_LISTING",
                "quantity", quantity,
                "timestamp", System.currentTimeMillis()
            ));
            return ResponseEntity.ok(response);

        } catch (IllegalStateException e) {
            log.warn("⚠️ Limit exceeded for vendor {}: {}", authentication.getName(), e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.FORBIDDEN);
        } catch (Exception e) {
            log.error("❌ Error tracking product listing: {}", e.getMessage(), e);
            return createErrorResponse("Failed to track product listing: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Track lead generation (called when vendor purchases leads)
     */
    @PostMapping("/usage/track/lead-generation")
    @PreAuthorize("hasRole('VENDOR') or hasRole('SELLER')")
    public ResponseEntity<Map<String, Object>> trackLeadGeneration(
            @RequestParam(defaultValue = "1") int quantity,
            Authentication authentication) {
        try {
            log.info("🎯 Tracking {} lead generation(s) for vendor: {}", quantity, authentication.getName());

            usageService.trackLeadGeneration(authentication.getName(), quantity);
            
            Map<String, Object> response = createSuccessResponse("Lead generation tracked successfully", Map.of(
                "action", "LEAD_GENERATION",
                "quantity", quantity,
                "timestamp", System.currentTimeMillis()
            ));
            return ResponseEntity.ok(response);

        } catch (IllegalStateException e) {
            log.warn("⚠️ Limit exceeded for vendor {}: {}", authentication.getName(), e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.FORBIDDEN);
        } catch (Exception e) {
            log.error("❌ Error tracking lead generation: {}", e.getMessage(), e);
            return createErrorResponse("Failed to track lead generation: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Track analytics access
     */
    @PostMapping("/usage/track/analytics-access")
    @PreAuthorize("hasRole('VENDOR') or hasRole('SELLER')")
    public ResponseEntity<Map<String, Object>> trackAnalyticsAccess(Authentication authentication) {
        try {
            log.info("📊 Tracking analytics access for vendor: {}", authentication.getName());

            usageService.trackAnalyticsAccess(authentication.getName());
            
            Map<String, Object> response = createSuccessResponse("Analytics access tracked successfully", Map.of(
                "action", "ANALYTICS_ACCESS",
                "timestamp", System.currentTimeMillis()
            ));
            return ResponseEntity.ok(response);

        } catch (IllegalStateException e) {
            log.warn("⚠️ Analytics access denied for vendor {}: {}", authentication.getName(), e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.FORBIDDEN);
        } catch (Exception e) {
            log.error("❌ Error tracking analytics access: {}", e.getMessage(), e);
            return createErrorResponse("Failed to track analytics access: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}
