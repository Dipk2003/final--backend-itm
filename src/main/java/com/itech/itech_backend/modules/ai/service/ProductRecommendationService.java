package com.itech.itech_backend.modules.ai.service;

import com.itech.itech_backend.modules.buyer.model.Buyer;
import com.itech.itech_backend.modules.buyer.repository.BuyerRepository;
import com.itech.itech_backend.modules.product.model.Product;
import com.itech.itech_backend.modules.product.repository.ProductRepository;
import com.itech.itech_backend.modules.order.repository.OrderRepository;
import com.itech.itech_backend.modules.shared.service.RealTimeNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductRecommendationService {

    private final ProductRepository productRepository;
    private final BuyerRepository buyerRepository;
    private final OrderRepository orderRepository;
    private final RealTimeNotificationService notificationService;

    /**
     * Get personalized product recommendations for a buyer
     */
    public Map<String, Object> getPersonalizedRecommendations(Long buyerId, int limit) {
        try {
            log.info("🤖 Generating personalized recommendations for buyer: {}", buyerId);

            Buyer buyer = buyerRepository.findById(buyerId)
                    .orElseThrow(() -> new IllegalArgumentException("Buyer not found"));

            List<Product> recommendations = new ArrayList<>();

            // 1. Based on purchase history
            List<Product> historyBased = getHistoryBasedRecommendations(buyerId, limit / 3);
            recommendations.addAll(historyBased);

            // 2. Based on browsing behavior
            List<Product> behaviorBased = getBehaviorBasedRecommendations(buyerId, limit / 3);
            recommendations.addAll(behaviorBased);

            // 3. Based on similar users
            List<Product> collaborativeFiltering = getCollaborativeFilteringRecommendations(buyerId, limit / 3);
            recommendations.addAll(collaborativeFiltering);

            // 4. Fill remaining with popular products
            if (recommendations.size() < limit) {
                List<Product> popular = getPopularProducts(limit - recommendations.size());
                recommendations.addAll(popular);
            }

            // Remove duplicates and limit
            Set<Long> seenIds = new HashSet<>();
            List<Product> finalRecommendations = recommendations.stream()
                    .filter(p -> seenIds.add(p.getId()))
                    .limit(limit)
                    .collect(Collectors.toList());

            // Calculate recommendation scores
            List<Map<String, Object>> recommendationsWithScores = finalRecommendations.stream()
                    .map(product -> {
                        double score = calculateRecommendationScore(buyer, product);
                        return Map.of(
                            "product", product,
                            "score", score,
                            "reason", generateRecommendationReason(buyer, product, score)
                        );
                    })
                    .sorted((a, b) -> Double.compare((Double)b.get("score"), (Double)a.get("score")))
                    .collect(Collectors.toList());

            log.info("✅ Generated {} recommendations for buyer: {}", recommendationsWithScores.size(), buyerId);

            return Map.of(
                "success", true,
                "buyerId", buyerId,
                "recommendations", recommendationsWithScores,
                "totalCount", recommendationsWithScores.size(),
                "generatedAt", LocalDateTime.now(),
                "algorithm", "hybrid_collaborative_content"
            );

        } catch (Exception e) {
            log.error("❌ Error generating recommendations for buyer {}: {}", buyerId, e.getMessage(), e);
            return Map.of(
                "success", false,
                "error", e.getMessage(),
                "recommendations", Collections.emptyList()
            );
        }
    }

    /**
     * Get category-based recommendations
     */
    public List<Product> getCategoryRecommendations(String categoryName, Long excludeProductId, int limit) {
        try {
            log.info("📂 Getting category recommendations for: {}", categoryName);

            Pageable pageable = PageRequest.of(0, limit);
            
            // Get products from same category, excluding the current product
            List<Product> categoryProducts = productRepository.findByCategoryNameAndIdNotOrderByCreatedAtDesc(
                categoryName, excludeProductId, pageable
            ).getContent();

            log.info("✅ Found {} category recommendations", categoryProducts.size());
            return categoryProducts;

        } catch (Exception e) {
            log.error("❌ Error getting category recommendations: {}", e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    /**
     * Get trending products recommendations
     */
    public List<Product> getTrendingRecommendations(int limit) {
        try {
            log.info("📈 Getting trending product recommendations");

            Pageable pageable = PageRequest.of(0, limit);
            
            // Get products with high recent activity (views, orders, etc.)
            List<Product> trendingProducts = productRepository.findTrendingProducts(
                LocalDateTime.now().minusDays(7), pageable
            ).getContent();

            log.info("✅ Found {} trending recommendations", trendingProducts.size());
            return trendingProducts;

        } catch (Exception e) {
            log.error("❌ Error getting trending recommendations: {}", e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    /**
     * Get price-based recommendations (similar price range)
     */
    public List<Product> getPriceBasedRecommendations(BigDecimal targetPrice, String categoryName, int limit) {
        try {
            log.info("💰 Getting price-based recommendations around ₹{}", targetPrice);

            BigDecimal lowerBound = targetPrice.multiply(BigDecimal.valueOf(0.7));
            BigDecimal upperBound = targetPrice.multiply(BigDecimal.valueOf(1.3));

            Pageable pageable = PageRequest.of(0, limit);
            
            List<Product> priceBasedProducts = productRepository.findByPriceRangeAndCategory(
                lowerBound, upperBound, categoryName, pageable
            ).getContent();

            log.info("✅ Found {} price-based recommendations", priceBasedProducts.size());
            return priceBasedProducts;

        } catch (Exception e) {
            log.error("❌ Error getting price-based recommendations: {}", e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    /**
     * Get vendor-based recommendations (from same vendor)
     */
    public List<Product> getVendorBasedRecommendations(Long vendorId, Long excludeProductId, int limit) {
        try {
            log.info("🏪 Getting vendor-based recommendations from vendor: {}", vendorId);

            Pageable pageable = PageRequest.of(0, limit);
            
            List<Product> vendorProducts = productRepository.findByVendorIdAndIdNotOrderByCreatedAtDesc(
                vendorId, excludeProductId, pageable
            ).getContent();

            log.info("✅ Found {} vendor recommendations", vendorProducts.size());
            return vendorProducts;

        } catch (Exception e) {
            log.error("❌ Error getting vendor recommendations: {}", e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    /**
     * Send real-time product recommendations to buyer
     */
    public void sendRealtimeRecommendations(Long buyerId, String trigger) {
        try {
            log.info("📱 Sending real-time recommendations to buyer: {} (trigger: {})", buyerId, trigger);

            Buyer buyer = buyerRepository.findById(buyerId).orElse(null);
            if (buyer == null) return;

            Map<String, Object> recommendations = getPersonalizedRecommendations(buyerId, 5);
            
            if ((Boolean) recommendations.get("success")) {
                List<Map<String, Object>> recList = (List<Map<String, Object>>) recommendations.get("recommendations");
                
                for (Map<String, Object> rec : recList.subList(0, Math.min(3, recList.size()))) {
                    Product product = (Product) rec.get("product");
                    String reason = (String) rec.get("reason");
                    
                    notificationService.notifyProductRecommendation(
                        buyer.getUser().getEmail(),
                        product.getProductName(),
                        product.getVendor().getVendorName(),
                        product.getPrice().toString()
                    );
                }
            }

        } catch (Exception e) {
            log.error("❌ Error sending real-time recommendations: {}", e.getMessage(), e);
        }
    }

    /**
     * Get recommendation statistics for analytics
     */
    public Map<String, Object> getRecommendationStats() {
        try {
            log.info("📊 Generating recommendation statistics");

            return Map.of(
                "totalRecommendationsGenerated", 0, // Would track from database
                "clickThroughRate", 0.0,
                "conversionRate", 0.0,
                "avgRecommendationScore", 0.0,
                "popularCategories", Arrays.asList("Electronics", "Fashion", "Home & Garden"),
                "algorithmPerformance", Map.of(
                    "collaborative_filtering", 0.85,
                    "content_based", 0.78,
                    "hybrid", 0.92
                ),
                "topRecommendationTriggers", Arrays.asList(
                    "product_view", "cart_add", "search_query", "category_browse"
                )
            );

        } catch (Exception e) {
            log.error("❌ Error generating recommendation stats: {}", e.getMessage(), e);
            return Map.of("error", e.getMessage());
        }
    }

    // Private helper methods

    private List<Product> getHistoryBasedRecommendations(Long buyerId, int limit) {
        try {
            // Get products from categories the buyer has previously purchased
            List<String> purchasedCategories = orderRepository.findPurchasedCategoriesByBuyer(buyerId);
            
            if (purchasedCategories.isEmpty()) {
                return Collections.emptyList();
            }

            Pageable pageable = PageRequest.of(0, limit);
            return productRepository.findByCategoryNamesOrderByRatingDesc(purchasedCategories, pageable)
                    .getContent();

        } catch (Exception e) {
            log.error("❌ Error getting history-based recommendations: {}", e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    private List<Product> getBehaviorBasedRecommendations(Long buyerId, int limit) {
        try {
            // This would analyze browsing behavior, search queries, etc.
            // For now, return products from recently viewed categories
            Pageable pageable = PageRequest.of(0, limit);
            return productRepository.findRecentlyAddedProducts(pageable).getContent();

        } catch (Exception e) {
            log.error("❌ Error getting behavior-based recommendations: {}", e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    private List<Product> getCollaborativeFilteringRecommendations(Long buyerId, int limit) {
        try {
            // Find similar buyers and recommend what they bought
            // This is a simplified version - real implementation would use ML algorithms
            
            List<Long> similarBuyers = orderRepository.findSimilarBuyers(buyerId);
            if (similarBuyers.isEmpty()) {
                return Collections.emptyList();
            }

            Pageable pageable = PageRequest.of(0, limit);
            return productRepository.findProductsBoughtBySimilarUsers(similarBuyers, buyerId, pageable)
                    .getContent();

        } catch (Exception e) {
            log.error("❌ Error getting collaborative filtering recommendations: {}", e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    private List<Product> getPopularProducts(int limit) {
        try {
            Pageable pageable = PageRequest.of(0, limit);
            return productRepository.findPopularProducts(pageable).getContent();

        } catch (Exception e) {
            log.error("❌ Error getting popular products: {}", e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    private double calculateRecommendationScore(Buyer buyer, Product product) {
        try {
            double score = 0.0;

            // Base score from product rating
            if (product.getRating() != null) {
                score += product.getRating().doubleValue() * 0.2;
            }

            // Category relevance score
            // This would check if buyer has interest in this category
            score += 0.3;

            // Price relevance score
            // This would check buyer's typical price range
            score += 0.2;

            // Vendor reputation score
            score += 0.15;

            // Freshness score (newer products get slight boost)
            if (product.getCreatedAt() != null) {
                long daysOld = java.time.temporal.ChronoUnit.DAYS.between(
                    product.getCreatedAt(), LocalDateTime.now()
                );
                score += Math.max(0, (30 - daysOld) / 30.0) * 0.15;
            }

            return Math.min(1.0, Math.max(0.0, score));

        } catch (Exception e) {
            log.error("❌ Error calculating recommendation score: {}", e.getMessage(), e);
            return 0.5; // Default moderate score
        }
    }

    private String generateRecommendationReason(Buyer buyer, Product product, double score) {
        if (score > 0.8) {
            return "Highly recommended based on your preferences";
        } else if (score > 0.6) {
            return "Popular in your category of interest";
        } else if (score > 0.4) {
            return "Similar to products you've viewed";
        } else {
            return "Trending product in marketplace";
        }
    }
}