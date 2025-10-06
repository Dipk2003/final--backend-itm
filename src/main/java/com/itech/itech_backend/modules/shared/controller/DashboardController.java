package com.itech.itech_backend.modules.shared.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
@Slf4j
@CrossOrigin(origins = {"http://localhost:3000", "http://127.0.0.1:3000"})
public class DashboardController {

    @GetMapping
    public ResponseEntity<Map<String, Object>> getDashboard(Authentication authentication) {
        try {
            log.info("📊 Dashboard accessed by user: {}", 
                authentication != null ? authentication.getName() : "anonymous");

            Map<String, Object> response = new HashMap<>();
            
            if (authentication != null) {
                String username = authentication.getName();
                String role = authentication.getAuthorities().toString();
                
                response.put("success", true);
                response.put("user", username);
                response.put("role", role);
                response.put("message", "Dashboard accessed successfully");
                response.put("timestamp", System.currentTimeMillis());
                
                // Add role-specific dashboard data
                if (role.contains("BUYER")) {
                    response.put("dashboardType", "buyer");
                    response.put("features", new String[]{
                        "product_browsing", "order_tracking", "wishlist", "notifications"
                    });
                } else if (role.contains("VENDOR") || role.contains("SELLER")) {
                    response.put("dashboardType", "vendor");
                    response.put("features", new String[]{
                        "product_management", "order_management", "analytics", "notifications"
                    });
                } else if (role.contains("ADMIN")) {
                    response.put("dashboardType", "admin");
                    response.put("features", new String[]{
                        "user_management", "product_approval", "analytics", "system_config"
                    });
                } else {
                    response.put("dashboardType", "user");
                    response.put("features", new String[]{
                        "profile_management", "notifications"
                    });
                }
                
                log.info("✅ Dashboard data sent for user {} with role {}", username, role);
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("error", "Authentication required");
                response.put("message", "Please login to access dashboard");
                return ResponseEntity.status(401).body(response);
            }

        } catch (Exception e) {
            log.error("❌ Error accessing dashboard: {}", e.getMessage(), e);
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("error", "Internal server error");
            errorResponse.put("message", "Failed to load dashboard");
            return ResponseEntity.status(500).body(errorResponse);
        }
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getDashboardStats(Authentication authentication) {
        try {
            if (authentication == null) {
                return ResponseEntity.status(401).body(Map.of(
                    "success", false,
                    "error", "Authentication required"
                ));
            }

            Map<String, Object> stats = new HashMap<>();
            stats.put("success", true);
            stats.put("totalProducts", 0);
            stats.put("totalOrders", 0);
            stats.put("totalRevenue", 0.0);
            stats.put("newNotifications", 0);

            return ResponseEntity.ok(stats);

        } catch (Exception e) {
            log.error("❌ Error getting dashboard stats: {}", e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of(
                "success", false,
                "error", "Failed to load dashboard statistics"
            ));
        }
    }

    @GetMapping("/user-info")
    public ResponseEntity<Map<String, Object>> getUserInfo(Authentication authentication) {
        try {
            if (authentication == null) {
                return ResponseEntity.status(401).body(Map.of(
                    "success", false,
                    "error", "Authentication required"
                ));
            }

            String username = authentication.getName();
            String authorities = authentication.getAuthorities().toString();

            Map<String, Object> userInfo = new HashMap<>();
            userInfo.put("success", true);
            userInfo.put("username", username);
            userInfo.put("role", authorities);
            userInfo.put("isAuthenticated", true);

            return ResponseEntity.ok(userInfo);

        } catch (Exception e) {
            log.error("❌ Error getting user info: {}", e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of(
                "success", false,
                "error", "Failed to load user information"
            ));
        }
    }
}