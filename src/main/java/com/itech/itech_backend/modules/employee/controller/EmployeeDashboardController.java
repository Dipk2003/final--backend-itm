package com.itech.itech_backend.modules.employee.controller;

import com.itech.itech_backend.modules.employee.service.EmployeeService;
import com.itech.itech_backend.modules.core.model.User;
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

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/employee/dashboard")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = {"http://localhost:3000", "http://127.0.0.1:3000"})
@PreAuthorize("hasRole('EMPLOYEE') or hasRole('DATA_ENTRY') or hasRole('ADMIN')")
public class EmployeeDashboardController {

    private final EmployeeService employeeService;

    /**
     * Get employee dashboard main page data
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getDashboard(Authentication authentication) {
        try {
            log.info("🏢 Employee dashboard access by: {}", authentication.getName());

            Map<String, Object> dashboard = employeeService.getEmployeeDashboard(authentication.getName());
            
            Map<String, Object> response = createSuccessResponse("Dashboard loaded successfully", dashboard);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Invalid employee access: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.FORBIDDEN);
        } catch (Exception e) {
            log.error("❌ Error loading employee dashboard: {}", e.getMessage(), e);
            return createErrorResponse("Failed to load dashboard: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get dashboard statistics
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getDashboardStats() {
        try {
            log.info("📊 Getting employee dashboard statistics");

            Map<String, Object> stats = employeeService.getEmployeeDashboardStats();
            
            Map<String, Object> response = createSuccessResponse("Statistics loaded successfully", stats);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error loading dashboard stats: {}", e.getMessage(), e);
            return createErrorResponse("Failed to load statistics: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get employee recent activity
     */
    @GetMapping("/recent-activity")
    public ResponseEntity<Map<String, Object>> getRecentActivity(Authentication authentication) {
        try {
            log.info("📋 Getting recent activity for: {}", authentication.getName());

            var activity = employeeService.getRecentActivity(authentication.getName());
            
            Map<String, Object> response = createSuccessResponse("Recent activity loaded successfully", activity);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error loading recent activity: {}", e.getMessage(), e);
            return createErrorResponse("Failed to load recent activity: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get employee permissions
     */
    @GetMapping("/permissions")
    public ResponseEntity<Map<String, Object>> getPermissions(Authentication authentication) {
        try {
            log.info("🔑 Getting permissions for: {}", authentication.getName());

            // Get user role from authentication
            String role = authentication.getAuthorities().toString();
            User.UserRole userRole;
            
            if (role.contains("EMPLOYEE")) {
                userRole = User.UserRole.EMPLOYEE;
            } else if (role.contains("DATA_ENTRY")) {
                userRole = User.UserRole.DATA_ENTRY;
            } else if (role.contains("ADMIN")) {
                userRole = User.UserRole.ADMIN;
            } else {
                userRole = User.UserRole.EMPLOYEE; // default
            }

            Map<String, Object> permissions = employeeService.getEmployeePermissions(userRole);
            
            Map<String, Object> response = createSuccessResponse("Permissions loaded successfully", permissions);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error loading permissions: {}", e.getMessage(), e);
            return createErrorResponse("Failed to load permissions: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get employee work summary
     */
    @GetMapping("/work-summary")
    public ResponseEntity<Map<String, Object>> getWorkSummary(Authentication authentication) {
        try {
            log.info("📈 Getting work summary for: {}", authentication.getName());

            Map<String, Object> summary = employeeService.getEmployeeWorkSummary(authentication.getName());
            
            Map<String, Object> response = createSuccessResponse("Work summary loaded successfully", summary);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error loading work summary: {}", e.getMessage(), e);
            return createErrorResponse("Failed to load work summary: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get all employees (Admin only)
     */
    @GetMapping("/employees")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> getAllEmployees(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search) {
        try {
            log.info("👥 Getting all employees - page: {}, size: {}, search: {}", page, size, search);

            Pageable pageable = PageRequest.of(page, size);
            Page<User> employees;

            if (search != null && !search.trim().isEmpty()) {
                employees = employeeService.searchEmployees(search, pageable);
            } else {
                employees = employeeService.getAllEmployees(pageable);
            }
            
            Map<String, Object> response = createSuccessResponse("Employees loaded successfully", Map.of(
                "employees", employees.getContent(),
                "totalElements", employees.getTotalElements(),
                "totalPages", employees.getTotalPages(),
                "currentPage", employees.getNumber(),
                "size", employees.getSize()
            ));
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error loading employees: {}", e.getMessage(), e);
            return createErrorResponse("Failed to load employees: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get employee by ID
     */
    @GetMapping("/employees/{id}")
    public ResponseEntity<Map<String, Object>> getEmployeeById(@PathVariable Long id) {
        try {
            log.info("🔍 Getting employee by ID: {}", id);

            var employee = employeeService.getEmployeeById(id);
            
            if (employee.isEmpty()) {
                return createErrorResponse("Employee not found", HttpStatus.NOT_FOUND);
            }

            Map<String, Object> response = createSuccessResponse("Employee loaded successfully", employee.get());
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error loading employee: {}", e.getMessage(), e);
            return createErrorResponse("Failed to load employee: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Update employee profile
     */
    @PutMapping("/profile")
    public ResponseEntity<Map<String, Object>> updateProfile(
            Authentication authentication,
            @RequestBody Map<String, Object> updates) {
        try {
            log.info("🔄 Updating employee profile for: {}", authentication.getName());

            // Get employee ID from email (this would be better with proper user service)
            // For now, assuming updates contain employee ID or we get it from auth
            Long employeeId = (Long) updates.get("id");
            if (employeeId == null) {
                return createErrorResponse("Employee ID is required", HttpStatus.BAD_REQUEST);
            }

            User updatedEmployee = employeeService.updateEmployeeProfile(employeeId, updates);
            
            Map<String, Object> response = createSuccessResponse("Profile updated successfully", updatedEmployee);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Invalid profile update: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("❌ Error updating profile: {}", e.getMessage(), e);
            return createErrorResponse("Failed to update profile: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Quick links for employee dashboard
     */
    @GetMapping("/quick-links")
    public ResponseEntity<Map<String, Object>> getQuickLinks() {
        try {
            log.info("🔗 Getting quick links for employee");

            Map<String, Object> quickLinks = Map.of(
                "categories", Map.of(
                    "title", "Category Management",
                    "description", "Manage product categories, sub-categories, and micro-categories",
                    "url", "/api/employee/category-management",
                    "icon", "category"
                ),
                "locations", Map.of(
                    "title", "Location Management", 
                    "description", "Manage cities, states, and pincode data",
                    "url", "/api/data-entry/locations",
                    "icon", "location"
                ),
                "statistics", Map.of(
                    "title", "Statistics Dashboard",
                    "description", "View work statistics and productivity metrics",
                    "url", "/api/employee/dashboard/stats",
                    "icon", "chart"
                ),
                "profile", Map.of(
                    "title", "My Profile",
                    "description", "Update personal information and settings",
                    "url", "/api/employee/dashboard/profile",
                    "icon", "user"
                )
            );
            
            Map<String, Object> response = createSuccessResponse("Quick links loaded successfully", quickLinks);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error loading quick links: {}", e.getMessage(), e);
            return createErrorResponse("Failed to load quick links: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get employee navigation menu
     */
    @GetMapping("/navigation")
    public ResponseEntity<Map<String, Object>> getNavigation(Authentication authentication) {
        try {
            log.info("🧭 Getting navigation for: {}", authentication.getName());

            String role = authentication.getAuthorities().toString();
            Map<String, Object> navigation = new HashMap<>();

            // Common navigation items
            navigation.put("dashboard", Map.of(
                "title", "Dashboard",
                "url", "/api/employee/dashboard",
                "icon", "dashboard"
            ));

            navigation.put("categories", Map.of(
                "title", "Categories",
                "url", "/api/employee/category-management",
                "icon", "category"
            ));

            navigation.put("locations", Map.of(
                "title", "Locations",
                "url", "/api/data-entry/locations", 
                "icon", "location"
            ));

            // Admin-specific items
            if (role.contains("ADMIN")) {
                navigation.put("employees", Map.of(
                    "title", "Employee Management",
                    "url", "/api/employee/dashboard/employees",
                    "icon", "users"
                ));
                navigation.put("reports", Map.of(
                    "title", "Reports",
                    "url", "/api/employee/dashboard/reports",
                    "icon", "report"
                ));
            }
            
            Map<String, Object> response = createSuccessResponse("Navigation loaded successfully", navigation);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error loading navigation: {}", e.getMessage(), e);
            return createErrorResponse("Failed to load navigation: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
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
}