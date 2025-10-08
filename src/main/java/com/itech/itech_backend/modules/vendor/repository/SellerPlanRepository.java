package com.itech.itech_backend.modules.vendor.repository;

import com.itech.itech_backend.modules.vendor.model.SellerPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface SellerPlanRepository extends JpaRepository<SellerPlan, Long> {

    /**
     * Find all active plans ordered by price ascending
     */
    @Query("SELECT sp FROM SellerPlan sp WHERE sp.isActive = true ORDER BY sp.monthlyPrice ASC")
    List<SellerPlan> findAllActiveOrderByPriceAsc();

    /**
     * Find plans by category and active status
     */
    List<SellerPlan> findByCategoryAndIsActiveOrderByPriceAsc(SellerPlan.PlanCategory category, boolean isActive);

    /**
     * Find active plans by category
     */
    @Query("SELECT sp FROM SellerPlan sp WHERE sp.category = :category AND sp.isActive = true ORDER BY sp.monthlyPrice ASC")
    List<SellerPlan> findActivePlansByCategory(@Param("category") SellerPlan.PlanCategory category);

    /**
     * Find plans by price range
     */
    @Query("""
        SELECT sp FROM SellerPlan sp 
        WHERE sp.isActive = true 
        AND sp.monthlyPrice BETWEEN :minPrice AND :maxPrice
        ORDER BY sp.monthlyPrice ASC
        """)
    List<SellerPlan> findByPriceRange(@Param("minPrice") BigDecimal minPrice, @Param("maxPrice") BigDecimal maxPrice);

    /**
     * Find plans with specific features
     */
    @Query("""
        SELECT sp FROM SellerPlan sp 
        WHERE sp.isActive = true
        AND (:hasAnalytics IS NULL OR sp.hasAdvancedAnalytics = :hasAnalytics)
        AND (:hasBulkUpload IS NULL OR sp.hasBulkUpload = :hasBulkUpload)
        AND (:hasPrioritySupport IS NULL OR sp.hasPrioritySupport = :hasPrioritySupport)
        AND (:hasApiAccess IS NULL OR sp.hasApiAccess = :hasApiAccess)
        ORDER BY sp.monthlyPrice ASC
        """)
    List<SellerPlan> findByFeatures(
            @Param("hasAnalytics") Boolean hasAnalytics,
            @Param("hasBulkUpload") Boolean hasBulkUpload, 
            @Param("hasPrioritySupport") Boolean hasPrioritySupport,
            @Param("hasApiAccess") Boolean hasApiAccess);

    /**
     * Find plans by billing cycle
     */
    List<SellerPlan> findByBillingCycleAndIsActiveOrderByMonthlyPriceAsc(SellerPlan.BillingCycle billingCycle, boolean isActive);

    /**
     * Find most popular plan (most subscriptions)
     */
    @Query("""
        SELECT sp FROM SellerPlan sp 
        WHERE sp.isActive = true
        AND sp.id = (
            SELECT sps.sellerPlan.id 
            FROM SellerPlanSubscription sps 
            WHERE sps.isActive = true
            GROUP BY sps.sellerPlan.id 
            ORDER BY COUNT(sps) DESC
            LIMIT 1
        )
        """)
    Optional<SellerPlan> findMostPopularPlan();

    /**
     * Find recommended plan for product count
     */
    @Query("""
        SELECT sp FROM SellerPlan sp 
        WHERE sp.isActive = true
        AND (sp.maxProducts IS NULL OR sp.maxProducts >= :productCount)
        ORDER BY sp.monthlyPrice ASC
        LIMIT 1
        """)
    Optional<SellerPlan> findRecommendedPlanForProducts(@Param("productCount") Integer productCount);

    /**
     * Find plans with unlimited products
     */
    @Query("SELECT sp FROM SellerPlan sp WHERE sp.isActive = true AND sp.maxProducts IS NULL ORDER BY sp.monthlyPrice ASC")
    List<SellerPlan> findPlansWithUnlimitedProducts();

    /**
     * Find plans with unlimited leads
     */
    @Query("SELECT sp FROM SellerPlan sp WHERE sp.isActive = true AND sp.maxLeadsPerMonth IS NULL ORDER BY sp.monthlyPrice ASC")
    List<SellerPlan> findPlansWithUnlimitedLeads();

    /**
     * Count active plans
     */
    long countByIsActive(boolean isActive);

    /**
     * Count plans by category
     */
    long countByCategoryAndIsActive(SellerPlan.PlanCategory category, boolean isActive);

    /**
     * Find cheapest plan in category
     */
    @Query("""
        SELECT sp FROM SellerPlan sp 
        WHERE sp.category = :category AND sp.isActive = true
        ORDER BY sp.monthlyPrice ASC
        LIMIT 1
        """)
    Optional<SellerPlan> findCheapestPlanInCategory(@Param("category") SellerPlan.PlanCategory category);

    /**
     * Find premium plans (above certain price threshold)
     */
    @Query("""
        SELECT sp FROM SellerPlan sp 
        WHERE sp.isActive = true AND sp.monthlyPrice > :priceThreshold
        ORDER BY sp.monthlyPrice ASC
        """)
    List<SellerPlan> findPremiumPlans(@Param("priceThreshold") BigDecimal priceThreshold);

    /**
     * Find plans by name pattern
     */
    @Query("""
        SELECT sp FROM SellerPlan sp 
        WHERE sp.isActive = true 
        AND LOWER(sp.planName) LIKE LOWER(CONCAT('%', :namePattern, '%'))
        ORDER BY sp.monthlyPrice ASC
        """)
    List<SellerPlan> findByNamePattern(@Param("namePattern") String namePattern);

    /**
     * Get plan statistics
     */
    @Query("""
        SELECT 
            COUNT(sp) as totalPlans,
            COUNT(CASE WHEN sp.isActive = true THEN 1 END) as activePlans,
            AVG(sp.monthlyPrice) as avgPrice,
            MIN(sp.monthlyPrice) as minPrice,
            MAX(sp.monthlyPrice) as maxPrice
        FROM SellerPlan sp
        """)
    Object[] getPlanStatistics();

    /**
     * Find plans suitable for small businesses (low product count, basic features)
     */
    @Query("""
        SELECT sp FROM SellerPlan sp 
        WHERE sp.isActive = true
        AND sp.category = 'BASIC'
        AND (sp.maxProducts IS NULL OR sp.maxProducts <= 100)
        ORDER BY sp.monthlyPrice ASC
        """)
    List<SellerPlan> findSmallBusinessPlans();

    /**
     * Find enterprise plans
     */
    @Query("""
        SELECT sp FROM SellerPlan sp 
        WHERE sp.isActive = true
        AND sp.category = 'ENTERPRISE'
        ORDER BY sp.monthlyPrice DESC
        """)
    List<SellerPlan> findEnterprisePlans();

    /**
     * Find plans with specific product limit range
     */
    @Query("""
        SELECT sp FROM SellerPlan sp 
        WHERE sp.isActive = true
        AND sp.maxProducts BETWEEN :minProducts AND :maxProducts
        ORDER BY sp.monthlyPrice ASC
        """)
    List<SellerPlan> findByProductLimitRange(@Param("minProducts") Integer minProducts, @Param("maxProducts") Integer maxProducts);

    /**
     * Find plans with API access
     */
    List<SellerPlan> findByHasApiAccessAndIsActiveOrderByMonthlyPriceAsc(boolean hasApiAccess, boolean isActive);

    /**
     * Find plans with advanced analytics
     */
    List<SellerPlan> findByHasAdvancedAnalyticsAndIsActiveOrderByMonthlyPriceAsc(boolean hasAdvancedAnalytics, boolean isActive);

    /**
     * Find plans with bulk upload feature
     */
    List<SellerPlan> findByHasBulkUploadAndIsActiveOrderByMonthlyPriceAsc(boolean hasBulkUpload, boolean isActive);

    /**
     * Find plans with priority support
     */
    List<SellerPlan> findByHasPrioritySupportAndIsActiveOrderByMonthlyPriceAsc(boolean hasPrioritySupport, boolean isActive);

    /**
     * Get category-wise plan count
     */
    @Query("""
        SELECT sp.category, COUNT(sp) 
        FROM SellerPlan sp 
        WHERE sp.isActive = true
        GROUP BY sp.category
        ORDER BY COUNT(sp) DESC
        """)
    List<Object[]> getCategoryWisePlanCount();

    /**
     * Find plans by discount percentage range
     */
    @Query("""
        SELECT sp FROM SellerPlan sp 
        WHERE sp.isActive = true
        AND sp.discountPercentage BETWEEN :minDiscount AND :maxDiscount
        ORDER BY sp.discountPercentage DESC, sp.monthlyPrice ASC
        """)
    List<SellerPlan> findByDiscountRange(@Param("minDiscount") BigDecimal minDiscount, @Param("maxDiscount") BigDecimal maxDiscount);

    /**
     * Find plans with any discount
     */
    @Query("""
        SELECT sp FROM SellerPlan sp 
        WHERE sp.isActive = true
        AND sp.discountPercentage > 0
        ORDER BY sp.discountPercentage DESC
        """)
    List<SellerPlan> findPlansWithDiscount();

    /**
     * Find upgrade path plans (plans with higher price than given amount)
     */
    @Query("""
        SELECT sp FROM SellerPlan sp 
        WHERE sp.isActive = true
        AND sp.monthlyPrice > :currentPrice
        ORDER BY sp.monthlyPrice ASC
        """)
    List<SellerPlan> findUpgradeOptions(@Param("currentPrice") BigDecimal currentPrice);

    /**
     * Check if plan name already exists
     */
    boolean existsByPlanNameIgnoreCaseAndIsActive(String planName, boolean isActive);
    
    /**
     * Check if plan name exists
     */
    boolean existsByPlanName(String planName);
    
    /**
     * Find all plans ordered by monthly price ascending
     */
    List<SellerPlan> findAllByOrderByMonthlyPriceAsc();

    /**
     * Find trial plans
     */
    @Query("""
        SELECT sp FROM SellerPlan sp 
        WHERE sp.isActive = true
        AND (sp.planName LIKE '%Trial%' OR sp.planName LIKE '%Free%' OR sp.monthlyPrice = 0)
        ORDER BY sp.monthlyPrice ASC
        """)
    List<SellerPlan> findTrialPlans();
}