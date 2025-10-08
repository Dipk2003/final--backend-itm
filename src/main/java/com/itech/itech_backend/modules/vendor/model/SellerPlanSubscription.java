package com.itech.itech_backend.modules.vendor.model;

import com.itech.itech_backend.modules.core.model.User;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "seller_plan_subscriptions", indexes = {
    @Index(name = "idx_subscription_seller", columnList = "seller_id"),
    @Index(name = "idx_subscription_plan", columnList = "plan_id"),
    @Index(name = "idx_subscription_status", columnList = "status"),
    @Index(name = "idx_subscription_expires", columnList = "expiresAt"),
    @Index(name = "idx_subscription_active", columnList = "isActive")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SellerPlanSubscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Seller and Plan References
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seller_id", nullable = false)
    private User seller; // Reference to seller user

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vendor_id")
    private Vendors vendor; // Reference to vendor profile if exists

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "plan_id", nullable = false)
    private SellerPlan plan;

    // Subscription Details
    @Column(nullable = false, unique = true, length = 50)
    private String subscriptionId; // Unique subscription identifier

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private SubscriptionStatus status = SubscriptionStatus.ACTIVE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SellerPlan.BillingCycle billingCycle;

    // Dates and Duration
    @Column(nullable = false)
    private LocalDateTime startsAt;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "trial_ends_at")
    private LocalDateTime trialEndsAt;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    @Column(name = "last_payment_at")
    private LocalDateTime lastPaymentAt;

    @Column(name = "next_payment_due")
    private LocalDateTime nextPaymentDue;

    // Pricing and Payment
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount; // Amount being paid

    @Column(precision = 10, scale = 2)
    private BigDecimal discountAmount; // Any discounts applied

    @Column(precision = 5, scale = 2)
    private BigDecimal taxRate; // Tax percentage

    @Column(precision = 10, scale = 2)
    private BigDecimal taxAmount; // Tax amount

    @Column(precision = 10, scale = 2)
    private BigDecimal totalAmount; // Final amount paid

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method")
    private SellerPlan.PaymentMethod paymentMethod;

    @Column(name = "payment_reference")
    private String paymentReference; // Payment gateway reference

    // Usage Tracking (Current Period)
    @Column(name = "products_used")
    @Builder.Default
    private Integer productsUsed = 0;

    @Column(name = "leads_used")
    @Builder.Default
    private Integer leadsUsed = 0;

    @Column(name = "inquiries_used")
    @Builder.Default
    private Integer inquiriesUsed = 0;

    @Column(name = "categories_used")
    @Builder.Default
    private Integer categoriesUsed = 0;

    @Column(name = "storage_used_mb")
    @Builder.Default
    private Long storageUsedMb = 0L;

    @Column(name = "api_calls_used")
    @Builder.Default
    private Long apiCallsUsed = 0L;

    // Subscription Management
    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "is_trial")
    @Builder.Default
    private Boolean isTrial = false;

    @Column(name = "auto_renew")
    @Builder.Default
    private Boolean autoRenew = true;

    @Column(name = "grace_period_days")
    @Builder.Default
    private Integer gracePeriodDays = 7;

    @Column(name = "cancellation_reason", length = 500)
    private String cancellationReason;

    @Column(name = "notes", length = 1000)
    private String notes; // Admin notes

    // Previous Plan (for downgrades/upgrades tracking)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "previous_plan_id")
    private SellerPlan previousPlan;

    @Column(name = "upgrade_downgrade_date")
    private LocalDateTime upgradeDowngradeDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "change_type")
    private ChangeType changeType;

    // Renewal and Billing
    @Column(name = "renewal_attempts")
    @Builder.Default
    private Integer renewalAttempts = 0;

    @Column(name = "last_renewal_attempt")
    private LocalDateTime lastRenewalAttempt;

    @Column(name = "payment_failed")
    @Builder.Default
    private Boolean paymentFailed = false;

    @Column(name = "payment_failure_reason")
    private String paymentFailureReason;

    // Discount and Promotions
    @Column(name = "coupon_code", length = 50)
    private String couponCode;

    @Column(name = "promotional_discount", precision = 5, scale = 2)
    private BigDecimal promotionalDiscount; // Percentage

    @Column(name = "referral_discount", precision = 5, scale = 2)
    private BigDecimal referralDiscount; // Percentage

    // Audit Fields
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "created_by")
    private String createdBy;

    @Column(name = "updated_by")
    private String updatedBy;

    // Enums
    public enum SubscriptionStatus {
        ACTIVE, EXPIRED, CANCELLED, SUSPENDED, TRIAL, PENDING_PAYMENT, 
        PAYMENT_FAILED, GRACE_PERIOD, PENDING_CANCELLATION
    }

    public enum ChangeType {
        UPGRADE, DOWNGRADE, RENEWAL, NEW_SUBSCRIPTION, REACTIVATION
    }

    // Utility Methods
    public boolean isExpired() {
        return expiresAt != null && expiresAt.isBefore(LocalDateTime.now());
    }

    public boolean isInTrial() {
        return isTrial != null && isTrial && 
               trialEndsAt != null && trialEndsAt.isAfter(LocalDateTime.now());
    }

    public boolean isInGracePeriod() {
        if (expiresAt == null || gracePeriodDays == null) return false;
        LocalDateTime gracePeriodEnd = expiresAt.plusDays(gracePeriodDays);
        LocalDateTime now = LocalDateTime.now();
        return now.isAfter(expiresAt) && now.isBefore(gracePeriodEnd);
    }

    public boolean needsPayment() {
        return status == SubscriptionStatus.PENDING_PAYMENT || 
               status == SubscriptionStatus.PAYMENT_FAILED ||
               (nextPaymentDue != null && nextPaymentDue.isBefore(LocalDateTime.now()));
    }

    public boolean canUseService() {
        return (isActive != null && isActive) && 
               (status == SubscriptionStatus.ACTIVE || 
                status == SubscriptionStatus.TRIAL ||
                isInGracePeriod());
    }

    public long getDaysUntilExpiry() {
        if (expiresAt == null) return -1;
        return java.time.Duration.between(LocalDateTime.now(), expiresAt).toDays();
    }

    public long getDaysInTrial() {
        if (!isInTrial()) return 0;
        return java.time.Duration.between(LocalDateTime.now(), trialEndsAt).toDays();
    }

    // Usage Limit Checks
    public boolean canAddProduct() {
        if (plan == null) return false;
        return plan.isWithinLimit("products", productsUsed != null ? productsUsed : 0);
    }

    public boolean canReceiveLead() {
        if (plan == null) return false;
        return plan.isWithinLimit("leads", leadsUsed != null ? leadsUsed : 0);
    }

    public boolean canReceiveInquiry() {
        if (plan == null) return false;
        return plan.isWithinLimit("inquiries", inquiriesUsed != null ? inquiriesUsed : 0);
    }

    public boolean canAddCategory() {
        if (plan == null) return false;
        return plan.isWithinLimit("categories", categoriesUsed != null ? categoriesUsed : 0);
    }

    public boolean hasFeature(String featureName) {
        return plan != null && plan.hasFeature(featureName);
    }

    // Usage Update Methods
    public void incrementProductUsage() {
        this.productsUsed = (this.productsUsed != null ? this.productsUsed : 0) + 1;
    }

    public void decrementProductUsage() {
        this.productsUsed = Math.max(0, (this.productsUsed != null ? this.productsUsed : 0) - 1);
    }

    public void incrementLeadUsage() {
        this.leadsUsed = (this.leadsUsed != null ? this.leadsUsed : 0) + 1;
    }

    public void incrementInquiryUsage() {
        this.inquiriesUsed = (this.inquiriesUsed != null ? this.inquiriesUsed : 0) + 1;
    }

    public void incrementCategoryUsage() {
        this.categoriesUsed = (this.categoriesUsed != null ? this.categoriesUsed : 0) + 1;
    }

    public void decrementCategoryUsage() {
        this.categoriesUsed = Math.max(0, (this.categoriesUsed != null ? this.categoriesUsed : 0) - 1);
    }

    public void incrementApiCallUsage() {
        this.apiCallsUsed = (this.apiCallsUsed != null ? this.apiCallsUsed : 0) + 1;
    }

    public void addStorageUsage(long sizeInMb) {
        this.storageUsedMb = (this.storageUsedMb != null ? this.storageUsedMb : 0) + sizeInMb;
    }

    public void removeStorageUsage(long sizeInMb) {
        this.storageUsedMb = Math.max(0, (this.storageUsedMb != null ? this.storageUsedMb : 0) - sizeInMb);
    }

    // Reset usage for new billing cycle
    public void resetUsageCounters() {
        this.productsUsed = 0;
        this.leadsUsed = 0;
        this.inquiriesUsed = 0;
        this.categoriesUsed = 0;
        this.apiCallsUsed = 0L;
        // Note: Storage usage typically doesn't reset
    }

    // Calculate prorated amount for plan changes
    public BigDecimal calculateProratedAmount(SellerPlan newPlan, LocalDateTime changeDate) {
        if (plan == null || newPlan == null || changeDate == null) return BigDecimal.ZERO;
        
        // Calculate remaining days in current period
        long totalDays = java.time.Duration.between(startsAt, expiresAt).toDays();
        long remainingDays = java.time.Duration.between(changeDate, expiresAt).toDays();
        
        if (totalDays <= 0 || remainingDays <= 0) return BigDecimal.ZERO;
        
        // Calculate prorated amounts
        BigDecimal currentPlanProratedRefund = amount.multiply(
            BigDecimal.valueOf(remainingDays)
        ).divide(BigDecimal.valueOf(totalDays), 2, java.math.RoundingMode.HALF_UP);
        
        BigDecimal newPlanProratedCharge = newPlan.getEffectivePrice(billingCycle)
            .multiply(BigDecimal.valueOf(remainingDays))
            .divide(BigDecimal.valueOf(totalDays), 2, java.math.RoundingMode.HALF_UP);
        
        return newPlanProratedCharge.subtract(currentPlanProratedRefund);
    }

    @PrePersist
    protected void onCreate() {
        if (subscriptionId == null) {
            subscriptionId = "SUB-" + System.currentTimeMillis() + "-" + 
                           (seller != null ? seller.getId() : "0");
        }
        if (gracePeriodDays == null) gracePeriodDays = 7;
        if (renewalAttempts == null) renewalAttempts = 0;
    }

    @PreUpdate
    protected void onUpdate() {
        // Update subscription status based on dates
        LocalDateTime now = LocalDateTime.now();
        
        if (isExpired() && status == SubscriptionStatus.ACTIVE) {
            if (isInGracePeriod()) {
                status = SubscriptionStatus.GRACE_PERIOD;
            } else {
                status = SubscriptionStatus.EXPIRED;
                isActive = false;
            }
        }
        
        if (isInTrial() && status != SubscriptionStatus.TRIAL) {
            status = SubscriptionStatus.TRIAL;
        }
    }
}