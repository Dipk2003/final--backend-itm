package com.itech.itech_backend.modules.vendor.repository;

import com.itech.itech_backend.modules.vendor.model.SellerPlanSubscription;
import com.itech.itech_backend.modules.vendor.entity.Vendor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface SellerPlanSubscriptionRepository extends JpaRepository<SellerPlanSubscription, Long> {

    /**
     * Find active subscription by vendor
     */
    @Query("""
        SELECT sps FROM SellerPlanSubscription sps 
        WHERE sps.vendor = :vendor 
        AND sps.isActive = true
        AND (sps.nextBillingDate IS NULL OR sps.nextBillingDate > CURRENT_TIMESTAMP)
        """)
    Optional<SellerPlanSubscription> findActiveSubscriptionByVendor(@Param("vendor") Vendor vendor);

    /**
     * Find all subscriptions by vendor
     */
    List<SellerPlanSubscription> findByVendorOrderBySubscriptionDateDesc(Vendor vendor);

    /**
     * Find active subscriptions
     */
    List<SellerPlanSubscription> findByIsActiveOrderBySubscriptionDateDesc(boolean isActive);

    /**
     * Count subscriptions by active status
     */
    long countByIsActive(boolean isActive);

    /**
     * Find subscriptions expiring within specified date
     */
    @Query("""
        SELECT sps FROM SellerPlanSubscription sps 
        WHERE sps.isActive = true
        AND sps.nextBillingDate <= :expiryDate
        ORDER BY sps.nextBillingDate ASC
        """)
    List<SellerPlanSubscription> findExpiringSubscriptions(@Param("expiryDate") LocalDateTime expiryDate);

    /**
     * Find subscriptions by plan
     */
    @Query("""
        SELECT sps FROM SellerPlanSubscription sps 
        WHERE sps.sellerPlan.id = :planId
        ORDER BY sps.subscriptionDate DESC
        """)
    List<SellerPlanSubscription> findByPlanId(@Param("planId") Long planId);

    /**
     * Find recent subscriptions
     */
    @Query("""
        SELECT sps FROM SellerPlanSubscription sps 
        WHERE sps.subscriptionDate >= :since
        ORDER BY sps.subscriptionDate DESC
        """)
    List<SellerPlanSubscription> findRecentSubscriptions(@Param("since") LocalDateTime since);

    /**
     * Get total revenue
     */
    @Query("SELECT COALESCE(SUM(sps.totalPaid), 0) FROM SellerPlanSubscription sps")
    BigDecimal getTotalRevenue();

    /**
     * Get monthly revenue
     */
    @Query("""
        SELECT COALESCE(SUM(sps.totalPaid), 0) 
        FROM SellerPlanSubscription sps 
        WHERE sps.subscriptionDate >= :startDate
        """)
    BigDecimal getMonthlyRevenue(@Param("startDate") LocalDateTime startDate);

    /**
     * Get subscription count by plan
     */
    @Query("""
        SELECT sp.planName, COUNT(sps) 
        FROM SellerPlanSubscription sps 
        JOIN sps.sellerPlan sp
        WHERE sps.isActive = true
        GROUP BY sp.id, sp.planName
        ORDER BY COUNT(sps) DESC
        """)
    List<Object[]> getSubscriptionCountByPlan();

    /**
     * Find subscriptions by billing cycle
     */
    @Query("""
        SELECT sps FROM SellerPlanSubscription sps 
        WHERE sps.billingCycle = :billingCycle
        AND sps.isActive = true
        ORDER BY sps.subscriptionDate DESC
        """)
    List<SellerPlanSubscription> findByBillingCycle(@Param("billingCycle") SellerPlanSubscription.BillingCycle billingCycle);

    /**
     * Find subscriptions by payment method
     */
    List<SellerPlanSubscription> findByPaymentMethodAndIsActiveOrderBySubscriptionDateDesc(String paymentMethod, boolean isActive);

    /**
     * Find cancelled subscriptions
     */
    @Query("""
        SELECT sps FROM SellerPlanSubscription sps 
        WHERE sps.isActive = false
        AND sps.cancelledAt IS NOT NULL
        ORDER BY sps.cancelledAt DESC
        """)
    List<SellerPlanSubscription> findCancelledSubscriptions();

    /**
     * Find cancelled subscriptions by reason
     */
    @Query("""
        SELECT sps FROM SellerPlanSubscription sps 
        WHERE sps.isActive = false
        AND sps.cancellationReason LIKE %:reason%
        ORDER BY sps.cancelledAt DESC
        """)
    List<SellerPlanSubscription> findCancelledByReason(@Param("reason") String reason);

    /**
     * Count subscriptions in date range
     */
    @Query("""
        SELECT COUNT(sps) FROM SellerPlanSubscription sps 
        WHERE sps.subscriptionDate BETWEEN :startDate AND :endDate
        """)
    long countSubscriptionsInPeriod(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    /**
     * Get revenue in date range
     */
    @Query("""
        SELECT COALESCE(SUM(sps.totalPaid), 0) 
        FROM SellerPlanSubscription sps 
        WHERE sps.subscriptionDate BETWEEN :startDate AND :endDate
        """)
    BigDecimal getRevenueInPeriod(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    /**
     * Find top paying customers
     */
    @Query("""
        SELECT sps.vendor, SUM(sps.totalPaid) as totalSpent
        FROM SellerPlanSubscription sps 
        GROUP BY sps.vendor
        ORDER BY totalSpent DESC
        """)
    List<Object[]> findTopPayingCustomers();

    /**
     * Find subscriptions needing renewal reminder
     */
    @Query("""
        SELECT sps FROM SellerPlanSubscription sps 
        WHERE sps.isActive = true
        AND sps.nextBillingDate BETWEEN :startDate AND :endDate
        ORDER BY sps.nextBillingDate ASC
        """)
    List<SellerPlanSubscription> findSubscriptionsNeedingRenewalReminder(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    /**
     * Find overdue subscriptions
     */
    @Query("""
        SELECT sps FROM SellerPlanSubscription sps 
        WHERE sps.isActive = true
        AND sps.nextBillingDate < CURRENT_TIMESTAMP
        ORDER BY sps.nextBillingDate ASC
        """)
    List<SellerPlanSubscription> findOverdueSubscriptions();

    /**
     * Get subscription statistics by month
     */
    @Query("""
        SELECT 
            YEAR(sps.subscriptionDate) as year,
            MONTH(sps.subscriptionDate) as month,
            COUNT(sps) as subscriptionCount,
            SUM(sps.totalPaid) as revenue
        FROM SellerPlanSubscription sps 
        WHERE sps.subscriptionDate >= :startDate
        GROUP BY YEAR(sps.subscriptionDate), MONTH(sps.subscriptionDate)
        ORDER BY year DESC, month DESC
        """)
    List<Object[]> getMonthlySubscriptionStats(@Param("startDate") LocalDateTime startDate);

    /**
     * Find subscriptions by vendor email
     */
    @Query("""
        SELECT sps FROM SellerPlanSubscription sps 
        WHERE sps.vendor.user.email = :email
        ORDER BY sps.subscriptionDate DESC
        """)
    List<SellerPlanSubscription> findByVendorEmail(@Param("email") String email);

    /**
     * Check if vendor has ever subscribed
     */
    @Query("""
        SELECT COUNT(sps) > 0 FROM SellerPlanSubscription sps 
        WHERE sps.vendor = :vendor
        """)
    boolean hasVendorEverSubscribed(@Param("vendor") Vendor vendor);

    /**
     * Find long-term subscribers (active for more than specified months)
     */
    @Query("""
        SELECT sps FROM SellerPlanSubscription sps 
        WHERE sps.isActive = true
        AND sps.subscriptionDate <= :cutoffDate
        ORDER BY sps.subscriptionDate ASC
        """)
    List<SellerPlanSubscription> findLongTermSubscribers(@Param("cutoffDate") LocalDateTime cutoffDate);

    /**
     * Get churn rate data
     */
    @Query("""
        SELECT 
            COUNT(CASE WHEN sps.isActive = true THEN 1 END) as activeCount,
            COUNT(CASE WHEN sps.isActive = false THEN 1 END) as cancelledCount,
            COUNT(*) as totalCount
        FROM SellerPlanSubscription sps 
        WHERE sps.subscriptionDate >= :startDate
        """)
    Object[] getChurnRateData(@Param("startDate") LocalDateTime startDate);

    /**
     * Find subscriptions by usage pattern (high usage)
     */
    @Query("""
        SELECT sps FROM SellerPlanSubscription sps 
        WHERE sps.isActive = true
        AND CAST(sps.usageStats['productsListed'] AS integer) > :productThreshold
        ORDER BY CAST(sps.usageStats['productsListed'] AS integer) DESC
        """)
    List<SellerPlanSubscription> findHighUsageSubscriptions(@Param("productThreshold") Integer productThreshold);

    /**
     * Find underutilized subscriptions (low usage)
     */
    @Query("""
        SELECT sps FROM SellerPlanSubscription sps 
        WHERE sps.isActive = true
        AND CAST(sps.usageStats['productsListed'] AS integer) < :productThreshold
        ORDER BY CAST(sps.usageStats['productsListed'] AS integer) ASC
        """)
    List<SellerPlanSubscription> findUnderutilizedSubscriptions(@Param("productThreshold") Integer productThreshold);

    /**
     * Get average subscription duration
     */
    @Query("""
        SELECT AVG(
            CASE 
                WHEN sps.cancelledAt IS NOT NULL 
                THEN DATEDIFF(sps.cancelledAt, sps.subscriptionDate)
                ELSE DATEDIFF(CURRENT_DATE, sps.subscriptionDate)
            END
        ) as avgDurationDays
        FROM SellerPlanSubscription sps
        """)
    Double getAverageSubscriptionDurationInDays();

    /**
     * Find subscriptions due for upgrade recommendation
     */
    @Query("""
        SELECT sps FROM SellerPlanSubscription sps 
        WHERE sps.isActive = true
        AND CAST(sps.usageStats['productsListed'] AS integer) >= (sps.sellerPlan.maxProducts * 0.8)
        ORDER BY CAST(sps.usageStats['productsListed'] AS integer) DESC
        """)
    List<SellerPlanSubscription> findSubscriptionsDueForUpgrade();

    /**
     * Find trial subscriptions
     */
    @Query("""
        SELECT sps FROM SellerPlanSubscription sps 
        WHERE sps.sellerPlan.monthlyPrice = 0
        OR sps.sellerPlan.planName LIKE '%Trial%'
        OR sps.sellerPlan.planName LIKE '%Free%'
        ORDER BY sps.subscriptionDate DESC
        """)
    List<SellerPlanSubscription> findTrialSubscriptions();

    /**
     * Find conversion from trial to paid
     */
    @Query("""
        SELECT COUNT(DISTINCT sps.vendor) 
        FROM SellerPlanSubscription sps 
        WHERE sps.vendor IN (
            SELECT trial.vendor FROM SellerPlanSubscription trial
            WHERE trial.sellerPlan.monthlyPrice = 0
        )
        AND sps.sellerPlan.monthlyPrice > 0
        """)
    long countTrialToPaidConversions();

    /**
     * Get retention rate by plan
     */
    @Query("""
        SELECT 
            sp.planName,
            COUNT(CASE WHEN sps.isActive = true THEN 1 END) as activeCount,
            COUNT(*) as totalCount,
            (COUNT(CASE WHEN sps.isActive = true THEN 1 END) * 100.0 / COUNT(*)) as retentionRate
        FROM SellerPlanSubscription sps 
        JOIN sps.sellerPlan sp
        GROUP BY sp.id, sp.planName
        ORDER BY retentionRate DESC
        """)
    List<Object[]> getRetentionRateByPlan();

    /**
     * Find subscriptions with payment failures
     */
    @Query("""
        SELECT sps FROM SellerPlanSubscription sps 
        WHERE sps.isActive = false
        AND sps.cancellationReason LIKE '%payment%'
        ORDER BY sps.cancelledAt DESC
        """)
    List<SellerPlanSubscription> findPaymentFailureSubscriptions();
    
    /**
     * Find subscriptions by vendor ID and status
     */
    Optional<SellerPlanSubscription> findByVendorIdAndStatus(Long vendorId, SellerPlanSubscription.SubscriptionStatus status);
    
    /**
     * Find subscriptions by status
     */
    List<SellerPlanSubscription> findByStatus(SellerPlanSubscription.SubscriptionStatus status);
    
    /**
     * Find subscriptions by plan and status
     */
    Long countBySellerPlanAndStatus(com.itech.itech_backend.modules.vendor.model.SellerPlan plan, SellerPlanSubscription.SubscriptionStatus status);
    
    /**
     * Count subscriptions by status
     */
    Long countByStatus(SellerPlanSubscription.SubscriptionStatus status);
    
    /**
     * Find expiring subscriptions by status and end date
     */
    List<SellerPlanSubscription> findByStatusAndEndDateBefore(SellerPlanSubscription.SubscriptionStatus status, java.time.LocalDateTime endDate);
}
