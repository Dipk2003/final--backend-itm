package com.itech.itech_backend.modules.vendor.service;

import com.itech.itech_backend.modules.vendor.model.SellerPlan;
import com.itech.itech_backend.modules.vendor.model.SellerPlanSubscription;
import com.itech.itech_backend.modules.vendor.repository.SellerPlanSubscriptionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class SellerPlanUsageService {

    private final SellerPlanSubscriptionRepository subscriptionRepository;
    private final SellerPlanService sellerPlanService;

    /**
     * Track product listing action
     */
    public void trackProductListing(String vendorEmail, int quantity) {
        log.info("📈 Tracking {} product listings for vendor: {}", quantity, vendorEmail);
        
        if (canPerformAction(vendorEmail, "LIST_PRODUCT", quantity)) {
            updateUsage(vendorEmail, "productsListed", quantity);
            log.info("✅ Product listing tracked successfully for vendor: {}", vendorEmail);
        } else {
            log.warn("⚠️ Product listing limit exceeded for vendor: {}", vendorEmail);
            throw new IllegalStateException("Product listing limit exceeded. Please upgrade your plan.");
        }
    }

    /**
     * Track lead generation action
     */
    public void trackLeadGeneration(String vendorEmail, int quantity) {
        log.info("🎯 Tracking {} lead generations for vendor: {}", quantity, vendorEmail);
        
        if (canPerformAction(vendorEmail, "PURCHASE_LEADS", quantity)) {
            updateUsage(vendorEmail, "leadsGenerated", quantity);
            log.info("✅ Lead generation tracked successfully for vendor: {}", vendorEmail);
        } else {
            log.warn("⚠️ Lead generation limit exceeded for vendor: {}", vendorEmail);
            throw new IllegalStateException("Lead generation limit exceeded. Please upgrade your plan.");
        }
    }

    /**
     * Track analytics access
     */
    public void trackAnalyticsAccess(String vendorEmail) {
        log.info("📊 Tracking analytics access for vendor: {}", vendorEmail);
        
        if (canPerformAction(vendorEmail, "ACCESS_ANALYTICS", 1)) {
            updateUsage(vendorEmail, "analyticsAccessed", 1);
            log.info("✅ Analytics access tracked successfully for vendor: {}", vendorEmail);
        } else {
            log.warn("⚠️ Analytics access not allowed for vendor: {}", vendorEmail);
            throw new IllegalStateException("Analytics access not included in your current plan.");
        }
    }

    /**
     * Track support ticket creation
     */
    public void trackSupportTicket(String vendorEmail) {
        log.info("🆘 Tracking support ticket for vendor: {}", vendorEmail);
        updateUsage(vendorEmail, "supportTicketsRaised", 1);
        log.info("✅ Support ticket tracked successfully for vendor: {}", vendorEmail);
    }

    /**
     * Get usage statistics for vendor
     */
    public Map<String, Object> getUsageStatistics(String vendorEmail) {
        log.info("📊 Getting usage statistics for vendor: {}", vendorEmail);
        
        Optional<SellerPlanSubscription> subscription = sellerPlanService.getActiveSubscriptionByEmail(vendorEmail);
        
        if (subscription.isEmpty()) {
            log.warn("⚠️ No active subscription found for vendor: {}", vendorEmail);
            return Map.of(
                "hasActivePlan", false,
                "message", "No active subscription found"
            );
        }

        SellerPlanSubscription sub = subscription.get();
        SellerPlan plan = sub.getSellerPlan();
        Map<String, Object> usage = sub.getUsageStats();

        return Map.of(
            "hasActivePlan", true,
            "planName", plan.getPlanName(),
            "planLimits", Map.of(
                "maxProducts", plan.getMaxProducts(),
                "maxLeadsPerMonth", plan.getMaxLeadsPerMonth(),
                "hasAdvancedAnalytics", plan.getHasAdvancedAnalytics(),
                "hasBulkUpload", plan.getHasBulkUpload(),
                "hasPrioritySupport", plan.getHasPrioritySupport()
            ),
            "currentUsage", usage,
            "utilizationPercent", Map.of(
                "products", calculateUtilization(
                    (Integer) usage.getOrDefault("productsListed", 0), 
                    plan.getMaxProducts()
                ),
                "leads", calculateUtilization(
                    (Integer) usage.getOrDefault("leadsGenerated", 0), 
                    plan.getMaxLeadsPerMonth()
                )
            ),
            "nextBillingDate", sub.getNextBillingDate(),
            "subscriptionStatus", sub.getIsActive() ? "ACTIVE" : "INACTIVE"
        );
    }

    /**
     * Check if vendor is close to limits (80% threshold)
     */
    public Map<String, Object> checkLimitAlerts(String vendorEmail) {
        log.info("⚠️ Checking limit alerts for vendor: {}", vendorEmail);
        
        Optional<SellerPlanSubscription> subscription = sellerPlanService.getActiveSubscriptionByEmail(vendorEmail);
        
        if (subscription.isEmpty()) {
            return Map.of("alerts", java.util.List.of());
        }

        SellerPlanSubscription sub = subscription.get();
        SellerPlan plan = sub.getSellerPlan();
        Map<String, Object> usage = sub.getUsageStats();
        
        java.util.List<Map<String, Object>> alerts = new java.util.ArrayList<>();

        // Product limit alert
        if (plan.getMaxProducts() != null) {
            int productsUsed = (Integer) usage.getOrDefault("productsListed", 0);
            double utilization = (double) productsUsed / plan.getMaxProducts();
            
            if (utilization >= 0.8) {
                alerts.add(Map.of(
                    "type", "PRODUCT_LIMIT",
                    "severity", utilization >= 0.95 ? "HIGH" : "MEDIUM",
                    "message", String.format("You've used %d of %d products (%.0f%%)", 
                        productsUsed, plan.getMaxProducts(), utilization * 100),
                    "suggestion", "Consider upgrading your plan to list more products"
                ));
            }
        }

        // Lead limit alert
        if (plan.getMaxLeadsPerMonth() != null) {
            int leadsUsed = (Integer) usage.getOrDefault("leadsGenerated", 0);
            double utilization = (double) leadsUsed / plan.getMaxLeadsPerMonth();
            
            if (utilization >= 0.8) {
                alerts.add(Map.of(
                    "type", "LEAD_LIMIT",
                    "severity", utilization >= 0.95 ? "HIGH" : "MEDIUM",
                    "message", String.format("You've used %d of %d leads this month (%.0f%%)", 
                        leadsUsed, plan.getMaxLeadsPerMonth(), utilization * 100),
                    "suggestion", "Consider upgrading your plan for more monthly leads"
                ));
            }
        }

        return Map.of(
            "alerts", alerts,
            "alertCount", alerts.size(),
            "hasHighPriorityAlerts", alerts.stream().anyMatch(alert -> "HIGH".equals(alert.get("severity")))
        );
    }

    /**
     * Get upgrade recommendations
     */
    public Map<String, Object> getUpgradeRecommendations(String vendorEmail) {
        log.info("💡 Getting upgrade recommendations for vendor: {}", vendorEmail);
        
        Optional<SellerPlanSubscription> subscription = sellerPlanService.getActiveSubscriptionByEmail(vendorEmail);
        
        if (subscription.isEmpty()) {
            return Map.of("recommendations", java.util.List.of());
        }

        SellerPlanSubscription sub = subscription.get();
        SellerPlan currentPlan = sub.getSellerPlan();
        Map<String, Object> usage = sub.getUsageStats();
        
        // Get higher tier plans
        java.util.List<SellerPlan> allPlans = sellerPlanService.getAllPlans();
        java.util.List<SellerPlan> upgradeOptions = allPlans.stream()
            .filter(plan -> plan.getMonthlyPrice().compareTo(currentPlan.getMonthlyPrice()) > 0)
            .limit(3)
            .toList();

        java.util.List<Map<String, Object>> recommendations = upgradeOptions.stream()
            .map(plan -> Map.of(
                "planId", plan.getId(),
                "planName", plan.getPlanName(),
                "monthlyPrice", plan.getMonthlyPrice(),
                "priceDifference", plan.getMonthlyPrice().subtract(currentPlan.getMonthlyPrice()),
                "benefits", getBenefitsOverCurrentPlan(currentPlan, plan),
                "recommendedFor", getRecommendationReasons(usage, plan)
            ))
            .toList();

        return Map.of(
            "currentPlan", Map.of(
                "planName", currentPlan.getPlanName(),
                "monthlyPrice", currentPlan.getMonthlyPrice()
            ),
            "recommendations", recommendations,
            "usage", usage
        );
    }

    // Private helper methods

    private boolean canPerformAction(String vendorEmail, String actionType, int quantity) {
        return sellerPlanService.canPerformAction(vendorEmail, actionType);
    }

    private void updateUsage(String vendorEmail, String usageType, int quantity) {
        Optional<SellerPlanSubscription> subscription = sellerPlanService.getActiveSubscriptionByEmail(vendorEmail);
        
        if (subscription.isEmpty()) {
            log.warn("⚠️ No active subscription found for vendor: {}", vendorEmail);
            return;
        }

        SellerPlanSubscription sub = subscription.get();
        Map<String, Object> usage = new java.util.HashMap<>(sub.getUsageStats());
        
        int currentValue = (Integer) usage.getOrDefault(usageType, 0);
        usage.put(usageType, currentValue + quantity);
        usage.put("lastUpdated", System.currentTimeMillis());
        
        sub.setUsageStats(usage);
        sub.setUpdatedAt(LocalDateTime.now());
        subscriptionRepository.save(sub);
        
        log.info("✅ Updated {} usage for vendor {}: {} -> {}", 
            usageType, vendorEmail, currentValue, currentValue + quantity);
    }

    private double calculateUtilization(Integer used, Integer limit) {
        if (limit == null || limit == 0) {
            return 0.0; // Unlimited
        }
        return Math.min(100.0, (used.doubleValue() / limit.doubleValue()) * 100);
    }

    private java.util.List<String> getBenefitsOverCurrentPlan(SellerPlan currentPlan, SellerPlan upgradePlan) {
        java.util.List<String> benefits = new java.util.ArrayList<>();
        
        // Product limit benefits
        if (upgradePlan.getMaxProducts() == null) {
            benefits.add("Unlimited product listings");
        } else if (currentPlan.getMaxProducts() != null && 
                   upgradePlan.getMaxProducts() > currentPlan.getMaxProducts()) {
            benefits.add(String.format("Increase product limit from %d to %d", 
                currentPlan.getMaxProducts(), upgradePlan.getMaxProducts()));
        }

        // Lead limit benefits
        if (upgradePlan.getMaxLeadsPerMonth() == null) {
            benefits.add("Unlimited monthly leads");
        } else if (currentPlan.getMaxLeadsPerMonth() != null && 
                   upgradePlan.getMaxLeadsPerMonth() > currentPlan.getMaxLeadsPerMonth()) {
            benefits.add(String.format("Increase lead limit from %d to %d per month", 
                currentPlan.getMaxLeadsPerMonth(), upgradePlan.getMaxLeadsPerMonth()));
        }

        // Feature benefits
        if (Boolean.TRUE.equals(upgradePlan.getHasAdvancedAnalytics()) && 
            !Boolean.TRUE.equals(currentPlan.getHasAdvancedAnalytics())) {
            benefits.add("Advanced analytics and reporting");
        }

        if (Boolean.TRUE.equals(upgradePlan.getHasBulkUpload()) && 
            !Boolean.TRUE.equals(currentPlan.getHasBulkUpload())) {
            benefits.add("Bulk product upload");
        }

        if (Boolean.TRUE.equals(upgradePlan.getHasPrioritySupport()) && 
            !Boolean.TRUE.equals(currentPlan.getHasPrioritySupport())) {
            benefits.add("Priority customer support");
        }

        return benefits;
    }

    private java.util.List<String> getRecommendationReasons(Map<String, Object> usage, SellerPlan plan) {
        java.util.List<String> reasons = new java.util.ArrayList<>();
        
        int productsUsed = (Integer) usage.getOrDefault("productsListed", 0);
        int leadsUsed = (Integer) usage.getOrDefault("leadsGenerated", 0);

        if (productsUsed > 50) {
            reasons.add("High product usage detected");
        }
        
        if (leadsUsed > 20) {
            reasons.add("High lead generation activity");
        }
        
        if (Boolean.TRUE.equals(plan.getHasAdvancedAnalytics())) {
            reasons.add("Better insights with advanced analytics");
        }

        if (Boolean.TRUE.equals(plan.getHasBulkUpload())) {
            reasons.add("Save time with bulk upload feature");
        }

        if (reasons.isEmpty()) {
            reasons.add("More features and higher limits");
        }

        return reasons;
    }
}