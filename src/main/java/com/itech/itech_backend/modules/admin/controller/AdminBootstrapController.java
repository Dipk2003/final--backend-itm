package com.itech.itech_backend.modules.admin.controller;

import com.itech.itech_backend.modules.shared.dto.RegisterRequestDto;
import com.itech.itech_backend.modules.admin.service.AdminBootstrapService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/bootstrap")
@RequiredArgsConstructor
@Slf4j
public class AdminBootstrapController {

    private final AdminBootstrapService adminBootstrapService;

    /**
     * Check if system needs initial setup (no admins exist)
     */
    @GetMapping("/setup-required")
    public ResponseEntity<Map<String, Object>> checkSetupRequired() {
        log.info("🔍 Checking if initial admin setup is required");
        
        boolean setupRequired = adminBootstrapService.isInitialSetupRequired();
        
        return ResponseEntity.ok(Map.of(
            "setupRequired", setupRequired,
            "message", setupRequired ? 
                "No admins found. Initial setup required." : 
                "System already has admin users."
        ));
    }

    /**
     * Create initial admin (only works if no admins exist)
     */
    @PostMapping("/create-initial-admin")
    public ResponseEntity<Map<String, Object>> createInitialAdmin(@Valid @RequestBody RegisterRequestDto dto) {
        log.info("🔐 Creating initial admin user: {}", dto.getEmail());
        
        try {
            Map<String, Object> result = adminBootstrapService.createInitialAdmin(dto);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("❌ Failed to create initial admin: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    /**
     * Create additional admin (requires existing admin authentication)
     */
    @PostMapping("/create-admin")
    public ResponseEntity<Map<String, Object>> createAdditionalAdmin(@Valid @RequestBody RegisterRequestDto dto) {
        log.info("👨‍💼 Creating additional admin user: {}", dto.getEmail());
        
        try {
            Map<String, Object> result = adminBootstrapService.createAdditionalAdmin(dto);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("❌ Failed to create additional admin: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    /**
     * Bulk create predefined admins for Indian Trade Mart
     */
    @PostMapping("/create-default-admins")
    public ResponseEntity<Map<String, Object>> createDefaultAdmins() {
        log.info("🏭 Creating default admins for Indian Trade Mart");
        
        try {
            Map<String, Object> result = adminBootstrapService.createDefaultAdmins();
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("❌ Failed to create default admins: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    /**
     * Get all admin users (for management)
     */
    @GetMapping("/admin-list")
    public ResponseEntity<List<Map<String, Object>>> getAllAdmins() {
        log.info("📋 Fetching all admin users");
        
        try {
            List<Map<String, Object>> adminList = adminBootstrapService.getAllAdmins();
            return ResponseEntity.ok(adminList);
        } catch (Exception e) {
            log.error("❌ Failed to fetch admin list: {}", e.getMessage());
            return ResponseEntity.badRequest().body(List.of());
        }
    }

    /**
     * Deactivate admin user
     */
    @PostMapping("/deactivate-admin/{adminId}")
    public ResponseEntity<Map<String, Object>> deactivateAdmin(@PathVariable Long adminId) {
        log.info("🔒 Deactivating admin ID: {}", adminId);
        
        try {
            Map<String, Object> result = adminBootstrapService.deactivateAdmin(adminId);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("❌ Failed to deactivate admin: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    /**
     * Activate admin user
     */
    @PostMapping("/activate-admin/{adminId}")
    public ResponseEntity<Map<String, Object>> activateAdmin(@PathVariable Long adminId) {
        log.info("🔓 Activating admin ID: {}", adminId);
        
        try {
            Map<String, Object> result = adminBootstrapService.activateAdmin(adminId);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("❌ Failed to activate admin: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }
}