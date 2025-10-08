package com.itech.itech_backend.modules.admin.service;

import com.itech.itech_backend.modules.shared.dto.RegisterRequestDto;
import com.itech.itech_backend.modules.admin.model.Admins;
import com.itech.itech_backend.modules.admin.repository.AdminsRepository;
import com.itech.itech_backend.modules.core.model.User;
import com.itech.itech_backend.modules.core.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class AdminBootstrapService {

    private final AdminsRepository adminsRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Check if initial admin setup is required
     */
    public boolean isInitialSetupRequired() {
        long activeAdminCount = adminsRepository.countActiveAdmins();
        log.info("🔍 Active admin count: {}", activeAdminCount);
        return activeAdminCount == 0;
    }

    /**
     * Create initial admin (only if no admins exist)
     */
    public Map<String, Object> createInitialAdmin(RegisterRequestDto dto) {
        if (!isInitialSetupRequired()) {
            throw new IllegalStateException("Initial setup not required. Admin users already exist.");
        }

        return createAdmin(dto, "INITIAL_ADMIN");
    }

    /**
     * Create additional admin
     */
    public Map<String, Object> createAdditionalAdmin(RegisterRequestDto dto) {
        return createAdmin(dto, "ADDITIONAL_ADMIN");
    }

    /**
     * Create default admins for Indian Trade Mart
     */
    public Map<String, Object> createDefaultAdmins() {
        List<Map<String, String>> defaultAdmins = Arrays.asList(
            Map.of(
                "name", "Main Admin",
                "email", "admin@indiantrademart.com",
                "phone", "9999999901",
                "department", "Administration",
                "designation", "System Administrator"
            ),
            Map.of(
                "name", "Operations Admin",
                "email", "operations@indiantrademart.com", 
                "phone", "9999999902",
                "department", "Operations",
                "designation", "Operations Manager"
            ),
            Map.of(
                "name", "Support Admin",
                "email", "support@indiantrademart.com",
                "phone", "9999999903", 
                "department", "Customer Support",
                "designation", "Support Manager"
            ),
            Map.of(
                "name", "Tech Admin",
                "email", "tech@indiantrademart.com",
                "phone", "9999999904",
                "department", "Technology",
                "designation", "Technical Administrator"
            ),
            Map.of(
                "name", "Business Admin", 
                "email", "business@indiantrademart.com",
                "phone", "9999999905",
                "department", "Business Development",
                "designation", "Business Manager"
            )
        );

        List<Map<String, Object>> createdAdmins = new ArrayList<>();
        List<String> skippedEmails = new ArrayList<>();

        for (Map<String, String> adminData : defaultAdmins) {
            try {
                // Check if admin already exists
                if (adminsRepository.existsByEmail(adminData.get("email"))) {
                    skippedEmails.add(adminData.get("email"));
                    continue;
                }

                RegisterRequestDto dto = new RegisterRequestDto();
                dto.setName(adminData.get("name"));
                dto.setEmail(adminData.get("email"));
                dto.setPhone(adminData.get("phone"));
                dto.setPassword("Admin@123"); // Default password
                dto.setRole("ADMIN");

                Map<String, Object> result = createAdmin(dto, "DEFAULT_ADMIN");
                result.put("department", adminData.get("department"));
                result.put("designation", adminData.get("designation"));
                createdAdmins.add(result);

            } catch (Exception e) {
                log.error("❌ Failed to create default admin: {}", adminData.get("email"), e);
                skippedEmails.add(adminData.get("email"));
            }
        }

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", String.format("Created %d default admins", createdAdmins.size()));
        response.put("createdAdmins", createdAdmins);
        response.put("skippedEmails", skippedEmails);
        response.put("totalCreated", createdAdmins.size());
        response.put("totalSkipped", skippedEmails.size());

        return response;
    }

    /**
     * Get all admins
     */
    public List<Map<String, Object>> getAllAdmins() {
        List<Admins> admins = adminsRepository.findAll();
        
        return admins.stream().map(admin -> {
            Map<String, Object> adminMap = new HashMap<>();
            adminMap.put("id", admin.getId());
            adminMap.put("name", admin.getName());
            adminMap.put("email", admin.getEmail());
            adminMap.put("phone", admin.getPhone());
            adminMap.put("department", admin.getDepartment());
            adminMap.put("designation", admin.getDesignation());
            adminMap.put("role", admin.getRole());
            adminMap.put("isActive", admin.isActive());
            adminMap.put("verified", admin.isVerified());
            adminMap.put("createdAt", admin.getCreatedAt());
            adminMap.put("updatedAt", admin.getUpdatedAt());
            return adminMap;
        }).collect(Collectors.toList());
    }

    /**
     * Deactivate admin
     */
    public Map<String, Object> deactivateAdmin(Long adminId) {
        Admins admin = adminsRepository.findById(adminId)
                .orElseThrow(() -> new IllegalArgumentException("Admin not found"));

        // Check if this is the last active admin
        long activeAdminCount = adminsRepository.countActiveAdmins();
        if (activeAdminCount <= 1) {
            throw new IllegalStateException("Cannot deactivate the last active admin");
        }

        admin.setActive(false);
        
        // Also deactivate corresponding user
        if (admin.getUser() != null) {
            admin.getUser().setIsActive(false);
            userRepository.save(admin.getUser());
        }
        
        adminsRepository.save(admin);

        return Map.of(
            "success", true,
            "message", "Admin deactivated successfully",
            "adminId", adminId,
            "adminName", admin.getName()
        );
    }

    /**
     * Activate admin
     */
    public Map<String, Object> activateAdmin(Long adminId) {
        Admins admin = adminsRepository.findById(adminId)
                .orElseThrow(() -> new IllegalArgumentException("Admin not found"));

        admin.setActive(true);
        
        // Also activate corresponding user
        if (admin.getUser() != null) {
            admin.getUser().setIsActive(true);
            userRepository.save(admin.getUser());
        }
        
        adminsRepository.save(admin);

        return Map.of(
            "success", true,
            "message", "Admin activated successfully",
            "adminId", adminId,
            "adminName", admin.getName()
        );
    }

    /**
     * Private method to create admin
     */
    private Map<String, Object> createAdmin(RegisterRequestDto dto, String type) {
        log.info("🔐 Creating {} admin: {}", type, dto.getEmail());

        // Validate required fields
        if (dto.getEmail() == null || dto.getEmail().trim().isEmpty()) {
            throw new IllegalArgumentException("Email is required");
        }
        if (dto.getName() == null || dto.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Name is required");
        }
        if (dto.getPassword() == null || dto.getPassword().trim().isEmpty()) {
            throw new IllegalArgumentException("Password is required");
        }

        // Check if admin already exists
        if (adminsRepository.existsByEmail(dto.getEmail())) {
            throw new IllegalArgumentException("Admin with this email already exists");
        }

        // Create User entity
        User user = User.builder()
                .name(dto.getName())
                .email(dto.getEmail())
                .phone(dto.getPhone())
                .password(passwordEncoder.encode(dto.getPassword()))
                .role(User.UserRole.ADMIN)
                .isVerified(true)
                .isActive(true)
                .build();

        user = userRepository.save(user);

        // Create Admin entity
        Admins admin = Admins.builder()
                .user(user)
                .name(dto.getName())
                .email(dto.getEmail())
                .phone(dto.getPhone())
                .password(passwordEncoder.encode(dto.getPassword()))
                .role("ADMIN")
                .department(dto.getDepartment() != null ? dto.getDepartment() : "Administration")
                .designation(dto.getDesignation() != null ? dto.getDesignation() : "Administrator")
                .verified(true)
                .isActive(true)
                .build();

        admin = adminsRepository.save(admin);

        log.info("✅ {} admin created successfully: {}", type, admin.getEmail());

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", type.replace("_", " ") + " created successfully");
        response.put("adminId", admin.getId());
        response.put("adminName", admin.getName());
        response.put("adminEmail", admin.getEmail());
        response.put("type", type);
        response.put("defaultPassword", type.equals("DEFAULT_ADMIN") ? "Admin@123" : null);

        return response;
    }
}