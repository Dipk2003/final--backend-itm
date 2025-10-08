package com.itech.itech_backend.modules.employee.controller;

import com.itech.itech_backend.modules.employee.dto.EmployeeRegistrationDto;
import com.itech.itech_backend.modules.employee.entity.EmployeeProfile;
import com.itech.itech_backend.modules.employee.service.EmployeeRegistrationService;
import com.itech.itech_backend.modules.shared.dto.RegisterRequestDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/employee")
@RequiredArgsConstructor
@Slf4j
public class EmployeeRegistrationController {

    private final EmployeeRegistrationService employeeRegistrationService;

    /**
     * Employee Registration (Self Registration with Admin Approval Required)
     */
    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> registerEmployee(@Valid @RequestBody EmployeeRegistrationDto dto) {
        log.info("🧑‍💼 Employee registration request: {}", dto.getWorkEmail());
        
        try {
            Map<String, Object> result = employeeRegistrationService.registerEmployee(dto);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("❌ Employee registration failed: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    /**
     * Get Pending Employee Approvals (Admin Only)
     */
    @GetMapping("/pending-approvals")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<EmployeeProfile>> getPendingApprovals() {
        log.info("📋 Fetching pending employee approvals");
        
        List<EmployeeProfile> pendingEmployees = employeeRegistrationService.getPendingEmployeeApprovals();
        return ResponseEntity.ok(pendingEmployees);
    }

    /**
     * Approve Employee Registration (Admin Only)
     */
    @PostMapping("/approve/{employeeId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> approveEmployee(@PathVariable Long employeeId) {
        log.info("✅ Approving employee ID: {}", employeeId);
        
        try {
            Map<String, Object> result = employeeRegistrationService.approveEmployee(employeeId);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("❌ Employee approval failed: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    /**
     * Reject Employee Registration (Admin Only)
     */
    @PostMapping("/reject/{employeeId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> rejectEmployee(
            @PathVariable Long employeeId,
            @RequestBody Map<String, String> rejectionData) {
        log.info("❌ Rejecting employee ID: {}", employeeId);
        
        try {
            String reason = rejectionData.get("reason");
            Map<String, Object> result = employeeRegistrationService.rejectEmployee(employeeId, reason);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("❌ Employee rejection failed: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    /**
     * Get Employee Registration Status
     */
    @GetMapping("/registration-status/{email}")
    public ResponseEntity<Map<String, Object>> getRegistrationStatus(@PathVariable String email) {
        log.info("🔍 Checking registration status for: {}", email);
        
        try {
            Map<String, Object> status = employeeRegistrationService.getRegistrationStatus(email);
            return ResponseEntity.ok(status);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    /**
     * Resend Approval Email to Admin
     */
    @PostMapping("/resend-approval-request/{employeeId}")
    public ResponseEntity<Map<String, Object>> resendApprovalRequest(@PathVariable Long employeeId) {
        log.info("📧 Resending approval request for employee ID: {}", employeeId);
        
        try {
            Map<String, Object> result = employeeRegistrationService.resendApprovalRequest(employeeId);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }
}