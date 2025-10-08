package com.itech.itech_backend.modules.payment.service;

import com.itech.itech_backend.modules.vendor.model.SellerPlanSubscription;
import com.itech.itech_backend.modules.vendor.service.SellerPlanService;
import com.itech.itech_backend.modules.order.model.Order;
import com.itech.itech_backend.modules.shared.service.SMSService;
import com.itech.itech_backend.modules.shared.service.EmailService;
import com.razorpay.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class EnhancedPaymentService {

    @Value("${razorpay.api.key:rzp_test_your_key_here}")
    private String razorpayApiKey;

    @Value("${razorpay.api.secret:your_secret_here}")
    private String razorpayApiSecret;

    @Value("${payment.webhook.secret:your_webhook_secret}")
    private String webhookSecret;

    private final SellerPlanService sellerPlanService;
    private final SMSService smsService;
    private final EmailService emailService;

    /**
     * Create Razorpay order for seller plan subscription
     */
    public Map<String, Object> createPlanSubscriptionOrder(Long vendorId, Long planId, String currency) {
        try {
            log.info("💳 Creating payment order for vendor {} plan {}", vendorId, planId);

            // Initialize Razorpay client
            RazorpayClient razorpay = new RazorpayClient(razorpayApiKey, razorpayApiSecret);

            // Get plan details
            var sellerPlan = sellerPlanService.getPlanById(planId);
            BigDecimal amount = sellerPlan.getMonthlyPrice();

            // Create order
            JSONObject orderRequest = new JSONObject();
            orderRequest.put("amount", amount.multiply(BigDecimal.valueOf(100)).intValue()); // Amount in paisa
            orderRequest.put("currency", currency.toUpperCase());
            orderRequest.put("receipt", generateReceiptId("PLAN", vendorId, planId));

            // Add notes for tracking
            JSONObject notes = new JSONObject();
            notes.put("vendor_id", vendorId);
            notes.put("plan_id", planId);
            notes.put("plan_name", sellerPlan.getPlanName());
            notes.put("subscription_type", "SELLER_PLAN");
            orderRequest.put("notes", notes);

            Order order = razorpay.Orders.create(orderRequest);
            
            log.info("✅ Payment order created: {}", order.get("id"));

            return Map.of(
                "success", true,
                "orderId", order.get("id"),
                "amount", amount,
                "currency", currency,
                "planName", sellerPlan.getPlanName(),
                "razorpayKeyId", razorpayApiKey
            );

        } catch (Exception e) {
            log.error("❌ Error creating payment order: {}", e.getMessage(), e);
            return Map.of(
                "success", false,
                "error", "Failed to create payment order: " + e.getMessage()
            );
        }
    }

    /**
     * Create Razorpay order for product purchase
     */
    public Map<String, Object> createProductOrder(Long buyerId, Long orderId, BigDecimal amount, String currency) {
        try {
            log.info("💳 Creating payment order for buyer {} order {}", buyerId, orderId);

            RazorpayClient razorpay = new RazorpayClient(razorpayApiKey, razorpayApiSecret);

            JSONObject orderRequest = new JSONObject();
            orderRequest.put("amount", amount.multiply(BigDecimal.valueOf(100)).intValue());
            orderRequest.put("currency", currency.toUpperCase());
            orderRequest.put("receipt", generateReceiptId("ORDER", buyerId, orderId));

            JSONObject notes = new JSONObject();
            notes.put("buyer_id", buyerId);
            notes.put("order_id", orderId);
            notes.put("payment_type", "PRODUCT_PURCHASE");
            orderRequest.put("notes", notes);

            Order order = razorpay.Orders.create(orderRequest);
            
            log.info("✅ Product payment order created: {}", order.get("id"));

            return Map.of(
                "success", true,
                "orderId", order.get("id"),
                "amount", amount,
                "currency", currency,
                "razorpayKeyId", razorpayApiKey
            );

        } catch (Exception e) {
            log.error("❌ Error creating product payment order: {}", e.getMessage(), e);
            return Map.of(
                "success", false,
                "error", "Failed to create payment order: " + e.getMessage()
            );
        }
    }

    /**
     * Verify payment signature
     */
    public boolean verifyPaymentSignature(String orderId, String paymentId, String signature) {
        try {
            log.info("🔍 Verifying payment signature for order: {}", orderId);

            String payload = orderId + "|" + paymentId;
            String expectedSignature = Utils.getHash(payload, razorpayApiSecret);

            boolean isValid = expectedSignature.equals(signature);
            log.info("✅ Payment signature verification: {}", isValid ? "SUCCESS" : "FAILED");

            return isValid;

        } catch (Exception e) {
            log.error("❌ Error verifying payment signature: {}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * Process successful plan subscription payment
     */
    public Map<String, Object> processSuccessfulPlanPayment(String paymentId, String orderId, 
                                                           Long vendorId, Long planId, String paymentMethod) {
        try {
            log.info("✅ Processing successful plan payment: {}", paymentId);

            // Fetch payment details from Razorpay
            RazorpayClient razorpay = new RazorpayClient(razorpayApiKey, razorpayApiSecret);
            Payment payment = razorpay.Payments.fetch(paymentId);

            // Activate plan subscription
            SellerPlanSubscription subscription = sellerPlanService.subscribeToPlan(vendorId, planId, paymentMethod);

            // Update subscription with payment details
            updateSubscriptionPaymentDetails(subscription, payment);

            // Send notifications
            sendPlanSubscriptionNotifications(vendorId, subscription, payment);

            log.info("🎉 Plan subscription activated for vendor: {}", vendorId);

            return Map.of(
                "success", true,
                "message", "Plan activated successfully",
                "subscriptionId", subscription.getId(),
                "planName", subscription.getSellerPlan().getPlanName()
            );

        } catch (Exception e) {
            log.error("❌ Error processing successful plan payment: {}", e.getMessage(), e);
            return Map.of(
                "success", false,
                "error", "Failed to activate plan: " + e.getMessage()
            );
        }
    }

    /**
     * Process webhook events
     */
    public void processWebhookEvent(JSONObject webhookData) {
        try {
            String event = webhookData.getString("event");
            log.info("📨 Processing webhook event: {}", event);

            switch (event) {
                case "payment.captured":
                    handlePaymentCaptured(webhookData.getJSONObject("payload"));
                    break;
                    
                case "payment.failed":
                    handlePaymentFailed(webhookData.getJSONObject("payload"));
                    break;
                    
                case "subscription.activated":
                    handleSubscriptionActivated(webhookData.getJSONObject("payload"));
                    break;
                    
                case "subscription.cancelled":
                    handleSubscriptionCancelled(webhookData.getJSONObject("payload"));
                    break;
                    
                default:
                    log.info("ℹ️ Unhandled webhook event: {}", event);
            }

        } catch (Exception e) {
            log.error("❌ Error processing webhook: {}", e.getMessage(), e);
        }
    }

    /**
     * Get payment statistics
     */
    public Map<String, Object> getPaymentStatistics() {
        try {
            log.info("📊 Generating payment statistics");

            // This would integrate with your payment tracking repository
            // For now, returning sample structure
            
            return Map.of(
                "totalPayments", 0,
                "successfulPayments", 0,
                "failedPayments", 0,
                "totalRevenue", BigDecimal.ZERO,
                "monthlyRevenue", BigDecimal.ZERO,
                "planSubscriptions", 0,
                "productPurchases", 0,
                "averageOrderValue", BigDecimal.ZERO,
                "paymentMethods", Map.of(
                    "card", 0,
                    "netbanking", 0,
                    "wallet", 0,
                    "upi", 0
                )
            );

        } catch (Exception e) {
            log.error("❌ Error generating payment statistics: {}", e.getMessage(), e);
            return Map.of("error", e.getMessage());
        }
    }

    // Private helper methods

    private String generateReceiptId(String type, Long id1, Long id2) {
        return String.format("%s_%d_%d_%d", type, id1, id2, System.currentTimeMillis());
    }

    private void updateSubscriptionPaymentDetails(SellerPlanSubscription subscription, Payment payment) {
        // This would update payment details in subscription
        // Implementation depends on your subscription model
        log.info("💰 Updated subscription payment details for: {}", subscription.getId());
    }

    private void sendPlanSubscriptionNotifications(Long vendorId, SellerPlanSubscription subscription, Payment payment) {
        try {
            // Get vendor details (you'd need to implement this)
            // For now, using placeholder
            String vendorName = "Vendor";
            String vendorEmail = "vendor@example.com";
            String vendorPhone = "+919999999999";

            // Send SMS notification
            smsService.sendPlanSubscriptionSMS(
                vendorPhone, 
                subscription.getSellerPlan().getPlanName(),
                subscription.getSellerPlan().getMonthlyPrice().toString()
            );

            // Send email notification
            String subject = "Plan Subscription Activated - ITM Platform";
            String emailContent = String.format(
                "Dear %s,\n\nYour %s plan subscription has been activated successfully!\n\n" +
                "Plan Details:\n- Plan: %s\n- Amount: ₹%s\n- Payment ID: %s\n\n" +
                "You can now start using all the features of your plan.\n\n" +
                "Best regards,\nITM Platform Team",
                vendorName,
                subscription.getSellerPlan().getPlanName(),
                subscription.getSellerPlan().getPlanName(),
                subscription.getSellerPlan().getMonthlyPrice(),
                payment.get("id")
            );

            emailService.sendEmail(vendorEmail, subject, emailContent);

        } catch (Exception e) {
            log.error("❌ Error sending plan subscription notifications: {}", e.getMessage(), e);
        }
    }

    private void handlePaymentCaptured(JSONObject payload) {
        try {
            JSONObject paymentEntity = payload.getJSONObject("payment").getJSONObject("entity");
            String paymentId = paymentEntity.getString("id");
            String orderId = paymentEntity.getString("order_id");
            
            log.info("💰 Payment captured: {} for order: {}", paymentId, orderId);

            // Extract notes to determine payment type
            if (paymentEntity.has("notes")) {
                JSONObject notes = paymentEntity.getJSONObject("notes");
                String subscriptionType = notes.optString("subscription_type");
                
                if ("SELLER_PLAN".equals(subscriptionType)) {
                    Long vendorId = notes.getLong("vendor_id");
                    Long planId = notes.getLong("plan_id");
                    
                    processSuccessfulPlanPayment(paymentId, orderId, vendorId, planId, "razorpay");
                }
            }

        } catch (Exception e) {
            log.error("❌ Error handling payment captured webhook: {}", e.getMessage(), e);
        }
    }

    private void handlePaymentFailed(JSONObject payload) {
        try {
            JSONObject paymentEntity = payload.getJSONObject("payment").getJSONObject("entity");
            String paymentId = paymentEntity.getString("id");
            String orderId = paymentEntity.getString("order_id");
            
            log.warn("⚠️ Payment failed: {} for order: {}", paymentId, orderId);

            // Handle payment failure - send notifications, update records, etc.
            
        } catch (Exception e) {
            log.error("❌ Error handling payment failed webhook: {}", e.getMessage(), e);
        }
    }

    private void handleSubscriptionActivated(JSONObject payload) {
        log.info("🎉 Subscription activated via webhook");
        // Handle subscription activation
    }

    private void handleSubscriptionCancelled(JSONObject payload) {
        log.info("❌ Subscription cancelled via webhook");
        // Handle subscription cancellation
    }
}