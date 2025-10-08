package com.itech.itech_backend.modules.vendor.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "seller_plans")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SellerPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String planCode; // BASIC, PREMIUM, ENTERPRISE

    @Column(nullable = false, length = 100)
    private String planName; // "Basic Plan", "Premium Plan", "Enterprise Plan"

    @Column(length = 500)
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal monthlyPrice;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal yearlyPrice;

    @Column(precision = 5, scale = 2)
    private BigDecimal discountPercentage; // Discount for yearly subscription

    // Plan Features and Limits
    @Column(name = "max_products")
    private Integer maxProducts; // -1 for unlimited

    @Column(name = "max_images_per_product")
    @Builder.Default
    private Integer maxImagesPerProduct = 5;

    @Column(name = "max_categories")
    private Integer maxCategories; // -1 for unlimited

    @Column(name = "max_leads_per_month")
    private Integer maxLeadsPerMonth; // -1 for unlimited

    @Column(name = "max_inquiries_per_month")
    private Integer maxInquiriesPerMonth; // -1 for unlimited

    @Column(name = "analytics_retention_days")
    @Builder.Default
    private Integer analyticsRetentionDays = 30; // Days to retain analytics data

    // Feature Flags
    @Column(name = "featured_listings")
    @Builder.Default
    private Boolean featuredListings = false;

    @Column(name = "priority_support")
    @Builder.Default
    private Boolean prioritySupport = false;

    @Column(name = "advanced_analytics")
    @Builder.Default
    private Boolean advancedAnalytics = false;

    @Column(name = "bulk_operations")
    @Builder.Default
    private Boolean bulkOperations = false;

    @Column(name = "api_access")
    @Builder.Default
    private Boolean apiAccess = false;

    @Column(name = "custom_branding")
    @Builder.Default
    private Boolean customBranding = false;

    @Column(name = "export_data")
    @Builder.Default
    private Boolean exportData = false;

    @Column(name = "multi_location")
    @Builder.Default
    private Boolean multiLocation = false;

    @Column(name = "inventory_management")
    @Builder.Default
    private Boolean inventoryManagement = false;

    @Column(name = "automated_responses")
    @Builder.Default
    private Boolean automatedResponses = false;

    @Column(name = "lead_scoring")
    @Builder.Default
    private Boolean leadScoring = false;

    @Column(name = "crm_integration")
    @Builder.Default
    private Boolean crmIntegration = false;

    // Marketing Features
    @Column(name = "promotional_campaigns")
    @Builder.Default
    private Boolean promotionalCampaigns = false;

    @Column(name = "social_media_integration")
    @Builder.Default
    private Boolean socialMediaIntegration = false;

    @Column(name = "email_marketing")
    @Builder.Default
    private Boolean emailMarketing = false;

    @Column(name = "seo_tools")
    @Builder.Default
    private Boolean seoTools = false;

    // Communication Features
    @Column(name = "chat_support")
    @Builder.Default
    private Boolean chatSupport = false;

    @Column(name = "video_calls")
    @Builder.Default
    private Boolean videoCalls = false;

    @Column(name = "whatsapp_integration")
    @Builder.Default
    private Boolean whatsappIntegration = false;

    // Plan Status and Visibility
    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "is_popular")
    @Builder.Default
    private Boolean isPopular = false;

    @Column(name = "is_recommended")
    @Builder.Default
    private Boolean isRecommended = false;

    @Column(name = "display_order")
    @Builder.Default
    private Integer displayOrder = 0;

    // Trial and Free Features
    @Column(name = "trial_days")
    @Builder.Default
    private Integer trialDays = 0;

    @Column(name = "free_tier")
    @Builder.Default
    private Boolean freeTier = false;

    // Payment and Billing
    @ElementCollection(fetch = FetchType.LAZY)
    @Enumerated(EnumType.STRING)
    @CollectionTable(name = "seller_plan_payment_methods", joinColumns = @JoinColumn(name = "plan_id"))
    @Column(name = "payment_method")
    private Set<PaymentMethod> supportedPaymentMethods;

    @Enumerated(EnumType.STRING)
    @Column(name = "billing_cycle")
    @Builder.Default
    private BillingCycle defaultBillingCycle = BillingCycle.MONTHLY;

    // Plan Metadata
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "seller_plan_features", joinColumns = @JoinColumn(name = "plan_id"))
    @Column(name = "feature_description", length = 200)
    private List<String> featureDescriptions; // For display purposes

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "seller_plan_limitations", joinColumns = @JoinColumn(name = "plan_id"))
    @Column(name = "limitation_description", length = 200)
    private List<String> limitations; // What's not included

    // Marketing and Display
    @Column(name = "marketing_text", length = 1000)
    private String marketingText;

    @Column(name = "cta_text", length = 50)
    @Builder.Default
    private String ctaText = "Get Started";

    @Column(name = "plan_color", length = 7)
    private String planColor; // Hex color for UI

    @Column(name = "plan_icon")
    private String planIcon; // Icon class or URL

    // Upgrade/Downgrade Rules
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "seller_plan_upgrade_paths", joinColumns = @JoinColumn(name = "from_plan_id"))
    @Column(name = "to_plan_id")
    private Set<Long> allowedUpgrades; // Plans this can upgrade to

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "seller_plan_downgrade_paths", joinColumns = @JoinColumn(name = "from_plan_id"))
    @Column(name = "to_plan_id")
    private Set<Long> allowedDowngrades; // Plans this can downgrade to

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
    public enum PaymentMethod {
        CREDIT_CARD, DEBIT_CARD, NET_BANKING, UPI, WALLET, 
        BANK_TRANSFER, RAZORPAY, STRIPE, PAYPAL
    }

    public enum BillingCycle {
        MONTHLY, YEARLY, QUARTERLY
    }

    public enum PlanType {
        FREE, BASIC, PREMIUM, ENTERPRISE, CUSTOM
    }

    // Utility Methods
    public boolean isUnlimitedProducts() {
        return maxProducts != null && maxProducts == -1;
    }

    public boolean isUnlimitedLeads() {
        return maxLeadsPerMonth != null && maxLeadsPerMonth == -1;
    }

    public boolean isUnlimitedInquiries() {
        return maxInquiriesPerMonth != null && maxInquiriesPerMonth == -1;
    }

    public boolean isUnlimitedCategories() {
        return maxCategories != null && maxCategories == -1;
    }

    public BigDecimal getEffectivePrice(BillingCycle cycle) {
        return switch (cycle) {
            case MONTHLY -> monthlyPrice;
            case YEARLY -> yearlyPrice;
            case QUARTERLY -> monthlyPrice.multiply(BigDecimal.valueOf(3));
            default -> monthlyPrice;
        };
    }

    public BigDecimal getSavings() {
        if (yearlyPrice != null && monthlyPrice != null) {
            BigDecimal yearlyFromMonthly = monthlyPrice.multiply(BigDecimal.valueOf(12));
            return yearlyFromMonthly.subtract(yearlyPrice);
        }
        return BigDecimal.ZERO;
    }

    public BigDecimal getSavingsPercentage() {
        BigDecimal savings = getSavings();
        if (savings.compareTo(BigDecimal.ZERO) > 0 && monthlyPrice != null) {
            BigDecimal yearlyFromMonthly = monthlyPrice.multiply(BigDecimal.valueOf(12));
            return savings.divide(yearlyFromMonthly, 4, java.math.RoundingMode.HALF_UP)
                          .multiply(BigDecimal.valueOf(100));
        }
        return BigDecimal.ZERO;
    }

    public boolean canUpgradeTo(Long targetPlanId) {
        return allowedUpgrades != null && allowedUpgrades.contains(targetPlanId);
    }

    public boolean canDowngradeTo(Long targetPlanId) {
        return allowedDowngrades != null && allowedDowngrades.contains(targetPlanId);
    }

    public PlanType getPlanType() {
        if (freeTier != null && freeTier) return PlanType.FREE;
        
        return switch (planCode != null ? planCode.toUpperCase() : "") {
            case "BASIC" -> PlanType.BASIC;
            case "PREMIUM" -> PlanType.PREMIUM;
            case "ENTERPRISE" -> PlanType.ENTERPRISE;
            default -> PlanType.CUSTOM;
        };
    }

    // Feature Check Methods
    public boolean hasFeature(String featureName) {
        return switch (featureName.toLowerCase()) {
            case "featured_listings" -> featuredListings != null && featuredListings;
            case "priority_support" -> prioritySupport != null && prioritySupport;
            case "advanced_analytics" -> advancedAnalytics != null && advancedAnalytics;
            case "bulk_operations" -> bulkOperations != null && bulkOperations;
            case "api_access" -> apiAccess != null && apiAccess;
            case "custom_branding" -> customBranding != null && customBranding;
            case "export_data" -> exportData != null && exportData;
            case "multi_location" -> multiLocation != null && multiLocation;
            case "inventory_management" -> inventoryManagement != null && inventoryManagement;
            case "automated_responses" -> automatedResponses != null && automatedResponses;
            case "lead_scoring" -> leadScoring != null && leadScoring;
            case "crm_integration" -> crmIntegration != null && crmIntegration;
            case "promotional_campaigns" -> promotionalCampaigns != null && promotionalCampaigns;
            case "social_media_integration" -> socialMediaIntegration != null && socialMediaIntegration;
            case "email_marketing" -> emailMarketing != null && emailMarketing;
            case "seo_tools" -> seoTools != null && seoTools;
            case "chat_support" -> chatSupport != null && chatSupport;
            case "video_calls" -> videoCalls != null && videoCalls;
            case "whatsapp_integration" -> whatsappIntegration != null && whatsappIntegration;
            default -> false;
        };
    }

    public boolean isWithinLimit(String limitType, int currentValue) {
        return switch (limitType.toLowerCase()) {
            case "products" -> maxProducts == null || maxProducts == -1 || currentValue < maxProducts;
            case "leads" -> maxLeadsPerMonth == null || maxLeadsPerMonth == -1 || currentValue < maxLeadsPerMonth;
            case "inquiries" -> maxInquiriesPerMonth == null || maxInquiriesPerMonth == -1 || currentValue < maxInquiriesPerMonth;
            case "categories" -> maxCategories == null || maxCategories == -1 || currentValue < maxCategories;
            default -> true;
        };
    }

    @PrePersist
    protected void onCreate() {
        if (displayOrder == null) displayOrder = 0;
        if (trialDays == null) trialDays = 0;
        if (analyticsRetentionDays == null) analyticsRetentionDays = 30;
        if (maxImagesPerProduct == null) maxImagesPerProduct = 5;
    }
}