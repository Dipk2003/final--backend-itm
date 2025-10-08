package com.itech.itech_backend.modules.vendor.service;

import com.itech.itech_backend.modules.vendor.model.SellerPlan;
import com.itech.itech_backend.modules.vendor.model.SellerPlanSubscription;
import com.itech.itech_backend.modules.vendor.repository.SellerPlanRepository;
import com.itech.itech_backend.modules.vendor.repository.SellerPlanSubscriptionRepository;
import com.itech.itech_backend.modules.vendor.entity.Vendor;
import com.itech.itech_backend.modules.vendor.repository.VendorRepository;
import com.itech.itech_backend.modules.core.model.User;
import com.itech.itech_backend.modules.core.repository.UserRepository;
import com.itech.itech_backend.modules.shared.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class SellerPlanService {

    private final SellerPlanRepository sellerPlanRepository;
    private final SellerPlanSubscriptionRepository subscriptionRepository;
    private final VendorRepository vendorRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    /**
     * Get all available seller plans
     */
    public List<SellerPlan> getAllPlans() {
        return sellerPlanRepository.findAllActiveOrderByPriceAsc();
    }

    /**
     * Get plans by category
     */
    public List<SellerPlan> getPlansByCategory(SellerPlan.PlanCategory category) {
        return sellerPlanRepository.findByCategoryAndIsActiveOrderByPriceAsc(category, true);
    }

    /**
     * Get plan by ID
     */
    public SellerPlan getPlanById(Long planId) {
        return sellerPlanRepository.findById(planId)
                .orElseThrow(() -> new IllegalArgumentException("Plan not found with ID: " + planId));
    }

    /**
     * Create new seller plan (Admin only)
     */
    public SellerPlan createPlan(SellerPlan plan) {
        log.info("💼 Creating new seller plan: {}", plan.getPlanName());
        
        // Validate plan data
        validatePlanData(plan);
        
        plan.setCreatedAt(LocalDateTime.now());
        plan.setIsActive(true);
        
        SellerPlan savedPlan = sellerPlanRepository.save(plan);
        log.info("✅ Seller plan created with ID: {}", savedPlan.getId());
        
        return savedPlan;
    }

    /**
     * Subscribe vendor to a plan
     */
    public SellerPlanSubscription subscribeToPlan(Long vendorId, Long planId, String paymentMethod) {
        log.info("📝 Subscribing vendor {} to plan {}", vendorId, planId);

        Vendor vendor = vendorRepository.findById(vendorId)
                .orElseThrow(() -> new IllegalArgumentException("Vendor not found"));
        
        SellerPlan plan = getPlanById(planId);

        // Check if vendor already has an active subscription
        Optional<SellerPlanSubscription> existingSubscription = 
                subscriptionRepository.findActiveSubscriptionByVendor(vendor);

        if (existingSubscription.isPresent()) {
            throw new IllegalArgumentException("Vendor already has an active subscription. Please upgrade or cancel current plan.");
        }

        // Create subscription
        SellerPlanSubscription subscription = SellerPlanSubscription.builder()
                .vendor(vendor)
                .sellerPlan(plan)
                .subscriptionDate(LocalDateTime.now())
                .isActive(true)
                .billingCycle(plan.getBillingCycle())
                .nextBillingDate(calculateNextBillingDate(plan.getBillingCycle()))
                .monthlyPrice(plan.getMonthlyPrice())
                .yearlyPrice(plan.getYearlyPrice())
                .totalPaid(BigDecimal.ZERO) // Will be updated after payment
                .paymentMethod(paymentMethod)
                .usageStats(Map.of(
                    "productsListed", 0,
                    "leadsGenerated", 0,
                    "analyticsAccessed", 0,
                    "supportTicketsRaised", 0
                ))
                .build();

        // Initialize usage tracking
        resetUsageLimits(subscription);

        SellerPlanSubscription savedSubscription = subscriptionRepository.save(subscription);

        // Send subscription confirmation email
        sendSubscriptionConfirmationEmail(vendor, plan, subscription);

        log.info("✅ Vendor {} subscribed to plan {} successfully", vendorId, planId);
        return savedSubscription;
    }

    /**
     * Check if vendor has active plan
     */
    public boolean hasActivePlan(String vendorEmail) {
        Optional<Vendor> vendorOpt = vendorRepository.findByUser_Email(vendorEmail);
        
        if (vendorOpt.isEmpty()) {
            return false;
        }

        Optional<SellerPlanSubscription> activeSubscription = 
                subscriptionRepository.findActiveSubscriptionByVendor(vendorOpt.get());

        return activeSubscription.isPresent() && 
               activeSubscription.get().getIsActive() &&
               !isSubscriptionExpired(activeSubscription.get());
    }

    /**
     * Get vendor's active subscription
     */
    public Optional<SellerPlanSubscription> getActiveSubscription(Long vendorId) {
        Vendor vendor = vendorRepository.findById(vendorId)
                .orElseThrow(() -> new IllegalArgumentException("Vendor not found"));
        
        return subscriptionRepository.findActiveSubscriptionByVendor(vendor);
    }

    /**
     * Get vendor's active subscription by email
     */
    public Optional<SellerPlanSubscription> getActiveSubscriptionByEmail(String vendorEmail) {
        Optional<Vendor> vendorOpt = vendorRepository.findByUser_Email(vendorEmail);
        
        if (vendorOpt.isEmpty()) {
            return Optional.empty();
        }

        return subscriptionRepository.findActiveSubscriptionByVendor(vendorOpt.get());
    }

    /**
     * Check and enforce plan limits
     */
    public boolean canPerformAction(String vendorEmail, String actionType) {
        Optional<SellerPlanSubscription> subscriptionOpt = getActiveSubscriptionByEmail(vendorEmail);
        
        if (subscriptionOpt.isEmpty()) {
            log.warn("⚠️ No active subscription found for vendor: {}", vendorEmail);
            return false;
        }

        SellerPlanSubscription subscription = subscriptionOpt.get();
        SellerPlan plan = subscription.getSellerPlan();

        return switch (actionType.toUpperCase()) {
            case "LIST_PRODUCT" -> canListMoreProducts(subscription, plan);
            case "PURCHASE_LEADS" -> canPurchaseLeads(subscription, plan);
            case "ACCESS_ANALYTICS" -> canAccessAnalytics(subscription, plan);
            case "BULK_UPLOAD" -> canUseBulkUpload(subscription, plan);
            case "PRIORITY_SUPPORT" -> canUsePrioritySupport(subscription, plan);
            case "API_ACCESS" -> canUseApiAccess(subscription, plan);
            default -> false;
        };
    }

    /**
     * Update usage statistics
     */
    public void updateUsageStats(String vendorEmail, String actionType, int quantity) {
        Optional<SellerPlanSubscription> subscriptionOpt = getActiveSubscriptionByEmail(vendorEmail);
        
        if (subscriptionOpt.isEmpty()) {
            return;
        }

        SellerPlanSubscription subscription = subscriptionOpt.get();
        Map<String, Object> usageStats = new HashMap<>(subscription.getUsageStats());

        switch (actionType.toUpperCase()) {
            case "PRODUCT_LISTED" -> {
                int current = (Integer) usageStats.getOrDefault("productsListed", 0);
                usageStats.put("productsListed", current + quantity);
            }
            case "LEADS_PURCHASED" -> {
                int current = (Integer) usageStats.getOrDefault("leadsGenerated", 0);
                usageStats.put("leadsGenerated", current + quantity);
            }
            case "ANALYTICS_ACCESSED" -> {
                int current = (Integer) usageStats.getOrDefault("analyticsAccessed", 0);
                usageStats.put("analyticsAccessed", current + 1);
            }
            case "SUPPORT_TICKET" -> {
                int current = (Integer) usageStats.getOrDefault("supportTicketsRaised", 0);
                usageStats.put("supportTicketsRaised", current + 1);
            }
        }

        subscription.setUsageStats(usageStats);
        subscription.setUpdatedAt(LocalDateTime.now());
        subscriptionRepository.save(subscription);

        log.info("📊 Updated usage stats for vendor {}: {} = {}", 
                 vendorEmail, actionType, usageStats.get(getUsageKey(actionType)));
    }

    /**
     * Upgrade subscription
     */
    public SellerPlanSubscription upgradeSubscription(Long vendorId, Long newPlanId) {
        log.info("⬆️ Upgrading subscription for vendor {} to plan {}", vendorId, newPlanId);

        Vendor vendor = vendorRepository.findById(vendorId)
                .orElseThrow(() -> new IllegalArgumentException("Vendor not found"));

        SellerPlanSubscription currentSubscription = subscriptionRepository.findActiveSubscriptionByVendor(vendor)
                .orElseThrow(() -> new IllegalArgumentException("No active subscription found"));

        SellerPlan newPlan = getPlanById(newPlanId);
        SellerPlan currentPlan = currentSubscription.getSellerPlan();

        // Validate upgrade
        if (newPlan.getMonthlyPrice().compareTo(currentPlan.getMonthlyPrice()) <= 0) {
            throw new IllegalArgumentException("New plan must be higher tier than current plan");
        }

        // Calculate prorated amount
        BigDecimal proratedAmount = calculateProratedAmount(currentSubscription, newPlan);

        // Update current subscription
        currentSubscription.setSellerPlan(newPlan);
        currentSubscription.setMonthlyPrice(newPlan.getMonthlyPrice());
        currentSubscription.setYearlyPrice(newPlan.getYearlyPrice());
        currentSubscription.setUpdatedAt(LocalDateTime.now());

        // Reset usage limits for new plan
        resetUsageLimits(currentSubscription);

        SellerPlanSubscription upgradedSubscription = subscriptionRepository.save(currentSubscription);

        // Send upgrade confirmation email
        sendUpgradeConfirmationEmail(vendor, currentPlan, newPlan, proratedAmount);

        log.info("✅ Subscription upgraded successfully for vendor {}", vendorId);
        return upgradedSubscription;
    }

    /**
     * Cancel subscription
     */
    public void cancelSubscription(Long vendorId, String cancellationReason) {
        log.info("❌ Cancelling subscription for vendor {}", vendorId);

        Vendor vendor = vendorRepository.findById(vendorId)
                .orElseThrow(() -> new IllegalArgumentException("Vendor not found"));

        SellerPlanSubscription subscription = subscriptionRepository.findActiveSubscriptionByVendor(vendor)
                .orElseThrow(() -> new IllegalArgumentException("No active subscription found"));

        subscription.setIsActive(false);
        subscription.setCancelledAt(LocalDateTime.now());
        subscription.setCancellationReason(cancellationReason);
        subscription.setUpdatedAt(LocalDateTime.now());

        subscriptionRepository.save(subscription);

        // Send cancellation confirmation email
        sendCancellationConfirmationEmail(vendor, subscription.getSellerPlan(), cancellationReason);

        log.info("✅ Subscription cancelled successfully for vendor {}", vendorId);
    }

    /**
     * Get subscription statistics
     */
    public Map<String, Object> getSubscriptionStatistics() {
        Map<String, Object> stats = new HashMap<>();
        
        stats.put("totalSubscriptions", subscriptionRepository.count());
        stats.put("activeSubscriptions", subscriptionRepository.countByIsActive(true));
        stats.put("cancelledSubscriptions", subscriptionRepository.countByIsActive(false));
        
        // Revenue statistics
        BigDecimal totalRevenue = subscriptionRepository.getTotalRevenue();
        BigDecimal monthlyRevenue = subscriptionRepository.getMonthlyRevenue(LocalDateTime.now().minusMonths(1));
        
        stats.put("totalRevenue", totalRevenue);
        stats.put("monthlyRevenue", monthlyRevenue);
        
        // Plan-wise breakdown
        List<Object[]> planBreakdown = subscriptionRepository.getSubscriptionCountByPlan();
        stats.put("planBreakdown", planBreakdown);
        
        // Recent subscriptions
        List<SellerPlanSubscription> recentSubscriptions = 
                subscriptionRepository.findRecentSubscriptions(LocalDateTime.now().minusDays(30));
        stats.put("recentSubscriptionsCount", recentSubscriptions.size());

        return stats;
    }

    /**
     * Get expiring subscriptions
     */
    public List<SellerPlanSubscription> getExpiringSubscriptions(int days) {
        LocalDateTime expiryThreshold = LocalDateTime.now().plusDays(days);
        return subscriptionRepository.findExpiringSubscriptions(expiryThreshold);
    }

    /**
     * Process subscription renewals
     */
    public void processSubscriptionRenewals() {
        log.info("🔄 Processing subscription renewals");

        List<SellerPlanSubscription> expiringSubscriptions = getExpiringSubscriptions(7);

        for (SellerPlanSubscription subscription : expiringSubscriptions) {
            try {
                processRenewal(subscription);
            } catch (Exception e) {
                log.error("❌ Failed to process renewal for subscription {}: {}", 
                         subscription.getId(), e.getMessage());
            }
        }

        log.info("✅ Processed {} subscription renewals", expiringSubscriptions.size());
    }

    // Private helper methods

    private void validatePlanData(SellerPlan plan) {
        if (plan.getPlanName() == null || plan.getPlanName().trim().isEmpty()) {
            throw new IllegalArgumentException("Plan name is required");
        }
        if (plan.getMonthlyPrice() == null || plan.getMonthlyPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Monthly price must be positive");
        }
        if (plan.getMaxProducts() != null && plan.getMaxProducts() < 0) {
            throw new IllegalArgumentException("Max products cannot be negative");
        }
    }

    private LocalDateTime calculateNextBillingDate(SellerPlan.BillingCycle billingCycle) {
        LocalDateTime now = LocalDateTime.now();
        return switch (billingCycle) {
            case MONTHLY -> now.plusMonths(1);
            case QUARTERLY -> now.plusMonths(3);
            case YEARLY -> now.plusYears(1);
        };
    }

    private void resetUsageLimits(SellerPlanSubscription subscription) {
        Map<String, Object> initialUsage = new HashMap<>();
        initialUsage.put("productsListed", 0);
        initialUsage.put("leadsGenerated", 0);
        initialUsage.put("analyticsAccessed", 0);
        initialUsage.put("supportTicketsRaised", 0);
        
        subscription.setUsageStats(initialUsage);
    }

    private boolean isSubscriptionExpired(SellerPlanSubscription subscription) {
        return subscription.getNextBillingDate() != null && 
               subscription.getNextBillingDate().isBefore(LocalDateTime.now());
    }

    private boolean canListMoreProducts(SellerPlanSubscription subscription, SellerPlan plan) {
        if (plan.getMaxProducts() == null) return true; // Unlimited
        
        int currentProducts = (Integer) subscription.getUsageStats().getOrDefault("productsListed", 0);
        return currentProducts < plan.getMaxProducts();
    }

    private boolean canPurchaseLeads(SellerPlanSubscription subscription, SellerPlan plan) {
        if (plan.getMaxLeadsPerMonth() == null) return true; // Unlimited
        
        int currentLeads = (Integer) subscription.getUsageStats().getOrDefault("leadsGenerated", 0);
        return currentLeads < plan.getMaxLeadsPerMonth();
    }

    private boolean canAccessAnalytics(SellerPlanSubscription subscription, SellerPlan plan) {
        return plan.getHasAdvancedAnalytics() != null && plan.getHasAdvancedAnalytics();
    }

    private boolean canUseBulkUpload(SellerPlanSubscription subscription, SellerPlan plan) {
        return plan.getHasBulkUpload() != null && plan.getHasBulkUpload();
    }

    private boolean canUsePrioritySupport(SellerPlanSubscription subscription, SellerPlan plan) {
        return plan.getHasPrioritySupport() != null && plan.getHasPrioritySupport();
    }

    private boolean canUseApiAccess(SellerPlanSubscription subscription, SellerPlan plan) {
        return plan.getHasApiAccess() != null && plan.getHasApiAccess();
    }

    private String getUsageKey(String actionType) {
        return switch (actionType.toUpperCase()) {
            case "PRODUCT_LISTED" -> "productsListed";
            case "LEADS_PURCHASED" -> "leadsGenerated";
            case "ANALYTICS_ACCESSED" -> "analyticsAccessed";
            case "SUPPORT_TICKET" -> "supportTicketsRaised";
            default -> "unknown";
        };
    }

    private BigDecimal calculateProratedAmount(SellerPlanSubscription currentSubscription, SellerPlan newPlan) {
        // Simple prorated calculation - can be enhanced based on business requirements
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime nextBilling = currentSubscription.getNextBillingDate();
        
        if (nextBilling == null || nextBilling.isBefore(now)) {
            return newPlan.getMonthlyPrice();
        }
        
        long daysRemaining = java.time.temporal.ChronoUnit.DAYS.between(now, nextBilling);
        long totalDaysInCycle = 30; // Assuming monthly billing
        
        BigDecimal proratedFactor = BigDecimal.valueOf(daysRemaining).divide(BigDecimal.valueOf(totalDaysInCycle), 2, java.math.RoundingMode.HALF_UP);
        BigDecimal priceDifference = newPlan.getMonthlyPrice().subtract(currentSubscription.getMonthlyPrice());
        
        return priceDifference.multiply(proratedFactor);
    }

    private void processRenewal(SellerPlanSubscription subscription) {
        // Update next billing date
        LocalDateTime newBillingDate = calculateNextBillingDate(subscription.getBillingCycle());
        subscription.setNextBillingDate(newBillingDate);
        
        // Reset monthly usage counters
        resetUsageLimits(subscription);
        
        subscription.setUpdatedAt(LocalDateTime.now());
        subscriptionRepository.save(subscription);
        
        // Send renewal confirmation email
        sendRenewalConfirmationEmail(subscription.getVendor(), subscription.getSellerPlan());
        
        log.info("✅ Renewed subscription {} for vendor {}", 
                 subscription.getId(), subscription.getVendor().getId());
    }

    // Email notification methods

    private void sendSubscriptionConfirmationEmail(Vendor vendor, SellerPlan plan, SellerPlanSubscription subscription) {
        try {
            String subject = String.format("Welcome to %s Plan - ITM Platform", plan.getPlanName());
            String body = String.format(
                "Dear %s,\n\n" +
                "Thank you for subscribing to the %s plan!\n\n" +
                "Plan Details:\n" +
                "- Plan: %s\n" +
                "- Monthly Price: ₹%,.2f\n" +
                "- Max Products: %s\n" +
                "- Max Leads/Month: %s\n" +
                "- Advanced Analytics: %s\n" +
                "- Bulk Upload: %s\n" +
                "- Priority Support: %s\n\n" +
                "Your subscription is now active and you can start using all the features.\n\n" +
                "Next Billing Date: %s\n\n" +
                "Best regards,\n" +
                "ITM Platform Team",
                vendor.getUser().getName(),
                plan.getPlanName(),
                plan.getPlanName(),
                plan.getMonthlyPrice(),
                plan.getMaxProducts() != null ? plan.getMaxProducts().toString() : "Unlimited",
                plan.getMaxLeadsPerMonth() != null ? plan.getMaxLeadsPerMonth().toString() : "Unlimited",
                plan.getHasAdvancedAnalytics() ? "Yes" : "No",
                plan.getHasBulkUpload() ? "Yes" : "No",
                plan.getHasPrioritySupport() ? "Yes" : "No",
                subscription.getNextBillingDate()
            );

            emailService.sendEmail(vendor.getUser().getEmail(), subject, body);
        } catch (Exception e) {
            log.error("❌ Failed to send subscription confirmation email", e);
        }
    }

    private void sendUpgradeConfirmationEmail(Vendor vendor, SellerPlan oldPlan, SellerPlan newPlan, BigDecimal proratedAmount) {
        try {
            String subject = String.format("Plan Upgraded to %s - ITM Platform", newPlan.getPlanName());
            String body = String.format(
                "Dear %s,\n\n" +
                "Your plan has been successfully upgraded!\n\n" +
                "Previous Plan: %s (₹%,.2f/month)\n" +
                "New Plan: %s (₹%,.2f/month)\n" +
                "Prorated Amount: ₹%,.2f\n\n" +
                "You now have access to all the enhanced features of your new plan.\n\n" +
                "Best regards,\n" +
                "ITM Platform Team",
                vendor.getUser().getName(),
                oldPlan.getPlanName(),
                oldPlan.getMonthlyPrice(),
                newPlan.getPlanName(),
                newPlan.getMonthlyPrice(),
                proratedAmount
            );

            emailService.sendEmail(vendor.getUser().getEmail(), subject, body);
        } catch (Exception e) {
            log.error("❌ Failed to send upgrade confirmation email", e);
        }
    }

    private void sendCancellationConfirmationEmail(Vendor vendor, SellerPlan plan, String reason) {
        try {
            String subject = "Subscription Cancelled - ITM Platform";
            String body = String.format(
                "Dear %s,\n\n" +
                "We're sorry to see you go! Your %s plan subscription has been cancelled.\n\n" +
                "Cancellation Reason: %s\n\n" +
                "Your current features will remain active until the end of your billing cycle.\n" +
                "You can resubscribe anytime from your dashboard.\n\n" +
                "If you have any feedback or need assistance, please don't hesitate to contact us.\n\n" +
                "Best regards,\n" +
                "ITM Platform Team",
                vendor.getUser().getName(),
                plan.getPlanName(),
                reason
            );

            emailService.sendEmail(vendor.getUser().getEmail(), subject, body);
        } catch (Exception e) {
            log.error("❌ Failed to send cancellation confirmation email", e);
        }
    }

    private void sendRenewalConfirmationEmail(Vendor vendor, SellerPlan plan) {
        try {
            String subject = String.format("%s Plan Renewed - ITM Platform", plan.getPlanName());
            String body = String.format(
                "Dear %s,\n\n" +
                "Your %s plan has been successfully renewed!\n\n" +
                "Your usage limits have been reset and you can continue using all the features.\n\n" +
                "Thank you for continuing with ITM Platform.\n\n" +
                "Best regards,\n" +
                "ITM Platform Team",
                vendor.getUser().getName(),
                plan.getPlanName()
            );

            emailService.sendEmail(vendor.getUser().getEmail(), subject, body);
        } catch (Exception e) {
            log.error("❌ Failed to send renewal confirmation email", e);
        }
    }
}