package com.itech.itech_backend.modules.employee.service;

import com.itech.itech_backend.modules.core.model.User;
import com.itech.itech_backend.modules.core.repository.UserRepository;
import com.itech.itech_backend.modules.buyer.model.Category;
import com.itech.itech_backend.modules.buyer.model.SubCategory;
import com.itech.itech_backend.modules.buyer.model.MicroCategory;
import com.itech.itech_backend.modules.buyer.service.BuyerCategoryService;
import com.itech.itech_backend.modules.core.model.Location;
import com.itech.itech_backend.modules.core.repository.LocationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class EmployeeService {

    private final UserRepository userRepository;
    private final BuyerCategoryService categoryService;
    private final LocationRepository locationRepository;

    /**
     * Get employee dashboard data
     */
    public Map<String, Object> getEmployeeDashboard(String email) {
        log.info("🏢 Getting employee dashboard for: {}", email);

        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            throw new IllegalArgumentException("Employee not found");
        }

        User employee = userOpt.get();
        if (!employee.hasRole("EMPLOYEE") && !employee.hasRole("DATA_ENTRY")) {
            throw new IllegalArgumentException("User is not an employee");
        }

        Map<String, Object> dashboard = new HashMap<>();
        dashboard.put("employee", mapEmployeeInfo(employee));
        dashboard.put("statistics", getEmployeeDashboardStats());
        dashboard.put("recentActivity", getRecentActivity(email));
        dashboard.put("permissions", getEmployeePermissions(employee.getRole()));

        log.info("✅ Employee dashboard loaded for: {}", email);
        return dashboard;
    }

    /**
     * Get employee dashboard statistics
     */
    public Map<String, Object> getEmployeeDashboardStats() {
        Map<String, Object> stats = new HashMap<>();
        
        try {
            // Category statistics
            long totalCategories = categoryService.getCategoryCount();
            long totalSubCategories = categoryService.getSubCategoryCount();
            long totalMicroCategories = categoryService.getMicroCategoryCount();
            
            stats.put("categories", Map.of(
                "total", totalCategories,
                "subCategories", totalSubCategories,
                "microCategories", totalMicroCategories,
                "activeCategories", categoryService.getActiveCategoryCount()
            ));
            
            // Location statistics
            long totalLocations = locationRepository.count();
            List<String> activeStates = locationRepository.findDistinctActiveStates();
            
            stats.put("locations", Map.of(
                "total", totalLocations,
                "activeStates", activeStates.size(),
                "states", activeStates
            ));
            
            // Today's work
            stats.put("todaysWork", Map.of(
                "categoriesAdded", 0, // This would come from audit logs
                "locationsAdded", 0,  // This would come from audit logs
                "updates", 0
            ));
            
        } catch (Exception e) {
            log.error("❌ Error getting dashboard stats: {}", e.getMessage());
            stats.put("error", "Could not load statistics");
        }
        
        return stats;
    }

    /**
     * Get recent activity for employee
     */
    public List<Map<String, Object>> getRecentActivity(String email) {
        // This would typically come from an audit log table
        // For now, returning mock data
        return List.of(
            Map.of(
                "action", "Created Category",
                "item", "Electronics",
                "timestamp", LocalDateTime.now().minusHours(2),
                "type", "category"
            ),
            Map.of(
                "action", "Updated Location",
                "item", "Mumbai, Maharashtra",
                "timestamp", LocalDateTime.now().minusHours(4),
                "type", "location"
            )
        );
    }

    /**
     * Get employee permissions based on role
     */
    public Map<String, Object> getEmployeePermissions(User.UserRole role) {
        Map<String, Object> permissions = new HashMap<>();
        
        switch (role) {
            case EMPLOYEE -> {
                permissions.put("categories", Map.of(
                    "view", true,
                    "create", true,
                    "edit", true,
                    "delete", false
                ));
                permissions.put("locations", Map.of(
                    "view", true,
                    "create", true,
                    "edit", true,
                    "delete", false
                ));
                permissions.put("products", Map.of(
                    "view", true,
                    "create", false,
                    "edit", false,
                    "delete", false
                ));
            }
            case DATA_ENTRY -> {
                permissions.put("categories", Map.of(
                    "view", true,
                    "create", true,
                    "edit", true,
                    "delete", false
                ));
                permissions.put("locations", Map.of(
                    "view", true,
                    "create", true,
                    "edit", true,
                    "delete", false
                ));
                permissions.put("products", Map.of(
                    "view", true,
                    "create", false,
                    "edit", true,
                    "delete", false
                ));
            }
            case ADMIN -> {
                permissions.put("categories", Map.of(
                    "view", true,
                    "create", true,
                    "edit", true,
                    "delete", true
                ));
                permissions.put("locations", Map.of(
                    "view", true,
                    "create", true,
                    "edit", true,
                    "delete", true
                ));
                permissions.put("products", Map.of(
                    "view", true,
                    "create", true,
                    "edit", true,
                    "delete", true
                ));
            }
            default -> {
                permissions.put("categories", Map.of(
                    "view", true,
                    "create", false,
                    "edit", false,
                    "delete", false
                ));
                permissions.put("locations", Map.of(
                    "view", true,
                    "create", false,
                    "edit", false,
                    "delete", false
                ));
            }
        }
        
        return permissions;
    }

    /**
     * Get all employees
     */
    public Page<User> getAllEmployees(Pageable pageable) {
        return userRepository.findByRoleInAndIsActiveTrue(
            List.of(User.UserRole.EMPLOYEE, User.UserRole.DATA_ENTRY), 
            pageable
        );
    }

    /**
     * Get employee by ID
     */
    public Optional<User> getEmployeeById(Long id) {
        return userRepository.findById(id)
                .filter(user -> user.hasRole("EMPLOYEE") || user.hasRole("DATA_ENTRY"));
    }

    /**
     * Update employee profile
     */
    public User updateEmployeeProfile(Long employeeId, Map<String, Object> updates) {
        User employee = getEmployeeById(employeeId)
                .orElseThrow(() -> new IllegalArgumentException("Employee not found"));

        // Update allowed fields
        if (updates.containsKey("name")) {
            employee.setName((String) updates.get("name"));
        }
        if (updates.containsKey("phone")) {
            employee.setPhone((String) updates.get("phone"));
        }
        if (updates.containsKey("address")) {
            employee.setAddress((String) updates.get("address"));
        }
        if (updates.containsKey("city")) {
            employee.setCity((String) updates.get("city"));
        }
        if (updates.containsKey("state")) {
            employee.setState((String) updates.get("state"));
        }

        employee.setUpdatedAt(LocalDateTime.now());
        return userRepository.save(employee);
    }

    /**
     * Get employee work summary
     */
    public Map<String, Object> getEmployeeWorkSummary(String email) {
        Map<String, Object> summary = new HashMap<>();
        
        // This would typically come from audit logs
        summary.put("thisWeek", Map.of(
            "categoriesCreated", 5,
            "locationsCreated", 12,
            "updates", 8
        ));
        
        summary.put("thisMonth", Map.of(
            "categoriesCreated", 23,
            "locationsCreated", 45,
            "updates", 67
        ));
        
        summary.put("topCategories", List.of(
            "Electronics", "Fashion", "Home & Garden"
        ));
        
        return summary;
    }

    /**
     * Search employees
     */
    public Page<User> searchEmployees(String searchTerm, Pageable pageable) {
        return userRepository.searchEmployeesByTerm(searchTerm, pageable);
    }

    // Private helper methods
    
    private Map<String, Object> mapEmployeeInfo(User employee) {
        Map<String, Object> info = new HashMap<>();
        info.put("id", employee.getId());
        info.put("name", employee.getName());
        info.put("email", employee.getEmail());
        info.put("phone", employee.getPhone());
        info.put("role", employee.getRole().name());
        info.put("isVerified", employee.getIsVerified());
        info.put("isActive", employee.getIsActive());
        info.put("city", employee.getCity());
        info.put("state", employee.getState());
        info.put("joinedAt", employee.getCreatedAt());
        info.put("lastUpdated", employee.getUpdatedAt());
        return info;
    }
}