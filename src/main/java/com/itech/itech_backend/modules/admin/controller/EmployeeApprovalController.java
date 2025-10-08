package com.itech.itech_backend.modules.admin.controller;

import com.itech.itech_backend.modules.employee.model.DataEntryRegistration;
import com.itech.itech_backend.modules.employee.model.EmployeeRegistration;
import com.itech.itech_backend.modules.core.model.User;
import com.itech.itech_backend.modules.employee.service.DataEntryRegistrationService;
import com.itech.itech_backend.modules.employee.service.EmployeeRegistrationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/registrations")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
public class EmployeeApprovalController {

    private final DataEntryRegistrationService dataEntryRegistrationService;
    private final EmployeeRegistrationService employeeRegistrationService;

    // ================================
    // DATA ENTRY REGISTRATION MANAGEMENT
    // ================================

    /**
     * Get all data entry registrations with filtering
     */
    @GetMapping("/data-entry")
    public ResponseEntity<Map<String, Object>> getAllDataEntryRegistrations(
            Pageable pageable,
            @RequestParam(required = false) DataEntryRegistration.ApprovalStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String state) {
        try {
            log.info("📋 Get data entry registrations - page: {}, status: {}, search: {}", 
                    pageable.getPageNumber(), status, search);

            Page<DataEntryRegistration> registrations = dataEntryRegistrationService
                    .getRegistrationsWithFilters(pageable, status, search, city, state);
            
            Map<String, Object> response = createSuccessResponse("Data entry registrations retrieved successfully", registrations);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting data entry registrations: {}", e.getMessage(), e);
            return createErrorResponse("Failed to retrieve registrations: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get data entry registration by ID
     */
    @GetMapping("/data-entry/{id}")
    public ResponseEntity<Map<String, Object>> getDataEntryRegistrationById(@PathVariable Long id) {
        try {
            log.info("🔍 Get data entry registration by ID: {}", id);

            DataEntryRegistration registration = dataEntryRegistrationService.getRegistrationById(id);
            if (registration == null) {
                return createErrorResponse("Registration not found", HttpStatus.NOT_FOUND);
            }

            Map<String, Object> response = createSuccessResponse("Registration retrieved successfully", registration);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting data entry registration: {}", e.getMessage(), e);
            return createErrorResponse("Failed to retrieve registration: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Approve data entry registration
     */
    @PostMapping("/data-entry/{id}/approve")
    public ResponseEntity<Map<String, Object>> approveDataEntryRegistration(
            @PathVariable Long id,
            @RequestBody Map<String, Object> approvalData) {
        try {
            log.info("✅ Approving data entry registration: {}", id);

            String adminComments = (String) approvalData.get("adminComments");
            String employeeId = (String) approvalData.get("employeeId");
            String temporaryPassword = (String) approvalData.get("temporaryPassword");

            DataEntryRegistration approved = dataEntryRegistrationService.approveRegistration(
                    id, adminComments, employeeId, temporaryPassword);

            Map<String, Object> response = createSuccessResponse("Data entry registration approved successfully", approved);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Invalid data entry registration approval: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("❌ Error approving data entry registration: {}", e.getMessage(), e);
            return createErrorResponse("Failed to approve registration: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Reject data entry registration
     */
    @PostMapping("/data-entry/{id}/reject")
    public ResponseEntity<Map<String, Object>> rejectDataEntryRegistration(
            @PathVariable Long id,
            @RequestBody Map<String, String> rejectionData) {
        try {
            log.info("❌ Rejecting data entry registration: {}", id);

            String rejectionReason = rejectionData.get("rejectionReason");
            String adminComments = rejectionData.get("adminComments");

            DataEntryRegistration rejected = dataEntryRegistrationService.rejectRegistration(
                    id, rejectionReason, adminComments);

            Map<String, Object> response = createSuccessResponse("Data entry registration rejected", rejected);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Invalid data entry registration rejection: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("❌ Error rejecting data entry registration: {}", e.getMessage(), e);
            return createErrorResponse("Failed to reject registration: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Schedule interview for data entry applicant
     */
    @PostMapping("/data-entry/{id}/schedule-interview")
    public ResponseEntity<Map<String, Object>> scheduleDataEntryInterview(
            @PathVariable Long id,
            @RequestBody Map<String, Object> interviewData) {
        try {
            log.info("📅 Scheduling interview for data entry registration: {}", id);

            String interviewDateTimeStr = (String) interviewData.get("interviewDateTime");
            String interviewerName = (String) interviewData.get("interviewerName");
            String notes = (String) interviewData.get("notes");

            LocalDateTime interviewDateTime = LocalDateTime.parse(interviewDateTimeStr);

            DataEntryRegistration updated = dataEntryRegistrationService.scheduleInterview(
                    id, interviewDateTime, interviewerName, notes);

            Map<String, Object> response = createSuccessResponse("Interview scheduled successfully", updated);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error scheduling interview: {}", e.getMessage(), e);
            return createErrorResponse("Failed to schedule interview: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Update interview feedback and assessment
     */
    @PostMapping("/data-entry/{id}/interview-feedback")
    public ResponseEntity<Map<String, Object>> updateDataEntryInterviewFeedback(
            @PathVariable Long id,
            @RequestBody Map<String, Object> feedbackData) {
        try {
            log.info("📝 Updating interview feedback for data entry registration: {}", id);

            String feedback = (String) feedbackData.get("feedback");
            Integer assessmentScore = (Integer) feedbackData.get("assessmentScore");
            Boolean passed = (Boolean) feedbackData.get("passed");

            DataEntryRegistration updated = dataEntryRegistrationService.updateInterviewFeedback(
                    id, feedback, assessmentScore, passed);

            Map<String, Object> response = createSuccessResponse("Interview feedback updated successfully", updated);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error updating interview feedback: {}", e.getMessage(), e);
            return createErrorResponse("Failed to update feedback: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ================================
    // EMPLOYEE REGISTRATION MANAGEMENT
    // ================================

    /**
     * Get all employee registrations with filtering
     */
    @GetMapping("/employee")
    public ResponseEntity<Map<String, Object>> getAllEmployeeRegistrations(
            Pageable pageable,
            @RequestParam(required = false) EmployeeRegistration.ApprovalStatus status,
            @RequestParam(required = false) EmployeeRegistration.Department department,
            @RequestParam(required = false) EmployeeRegistration.EmployeeRole role,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String state) {
        try {
            log.info("👥 Get employee registrations - page: {}, status: {}, dept: {}, role: {}", 
                    pageable.getPageNumber(), status, department, role);

            Page<EmployeeRegistration> registrations = employeeRegistrationService
                    .getRegistrationsWithFilters(pageable, status, department, role, search, city, state);
            
            Map<String, Object> response = createSuccessResponse("Employee registrations retrieved successfully", registrations);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting employee registrations: {}", e.getMessage(), e);
            return createErrorResponse("Failed to retrieve registrations: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get employee registration by ID
     */
    @GetMapping("/employee/{id}")
    public ResponseEntity<Map<String, Object>> getEmployeeRegistrationById(@PathVariable Long id) {
        try {
            log.info("🔍 Get employee registration by ID: {}", id);

            EmployeeRegistration registration = employeeRegistrationService.getRegistrationById(id);
            if (registration == null) {
                return createErrorResponse("Registration not found", HttpStatus.NOT_FOUND);
            }

            Map<String, Object> response = createSuccessResponse("Registration retrieved successfully", registration);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting employee registration: {}", e.getMessage(), e);
            return createErrorResponse("Failed to retrieve registration: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Approve employee registration
     */
    @PostMapping("/employee/{id}/approve")
    public ResponseEntity<Map<String, Object>> approveEmployeeRegistration(
            @PathVariable Long id,
            @RequestBody Map<String, Object> approvalData) {
        try {
            log.info("✅ Approving employee registration: {}", id);

            String adminComments = (String) approvalData.get("adminComments");
            String employeeId = (String) approvalData.get("employeeId");
            String temporaryPassword = (String) approvalData.get("temporaryPassword");
            Integer offeredSalary = (Integer) approvalData.get("offeredSalary");
            String joiningDate = (String) approvalData.get("joiningDate");

            EmployeeRegistration approved = employeeRegistrationService.approveRegistration(
                    id, adminComments, employeeId, temporaryPassword, offeredSalary, joiningDate);

            Map<String, Object> response = createSuccessResponse("Employee registration approved successfully", approved);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Invalid employee registration approval: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("❌ Error approving employee registration: {}", e.getMessage(), e);
            return createErrorResponse("Failed to approve registration: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Reject employee registration
     */
    @PostMapping("/employee/{id}/reject")
    public ResponseEntity<Map<String, Object>> rejectEmployeeRegistration(
            @PathVariable Long id,
            @RequestBody Map<String, String> rejectionData) {
        try {
            log.info("❌ Rejecting employee registration: {}", id);

            String rejectionReason = rejectionData.get("rejectionReason");
            String adminComments = rejectionData.get("adminComments");

            EmployeeRegistration rejected = employeeRegistrationService.rejectRegistration(
                    id, rejectionReason, adminComments);

            Map<String, Object> response = createSuccessResponse("Employee registration rejected", rejected);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Invalid employee registration rejection: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("❌ Error rejecting employee registration: {}", e.getMessage(), e);
            return createErrorResponse("Failed to reject registration: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Schedule interview for employee applicant
     */
    @PostMapping("/employee/{id}/schedule-interview")
    public ResponseEntity<Map<String, Object>> scheduleEmployeeInterview(
            @PathVariable Long id,
            @RequestBody Map<String, Object> interviewData) {
        try {
            log.info("📅 Scheduling interview for employee registration: {}", id);

            String interviewDateTimeStr = (String) interviewData.get("interviewDateTime");
            String interviewerName = (String) interviewData.get("interviewerName");
            Integer round = (Integer) interviewData.get("round");
            String notes = (String) interviewData.get("notes");

            LocalDateTime interviewDateTime = LocalDateTime.parse(interviewDateTimeStr);

            EmployeeRegistration updated = employeeRegistrationService.scheduleInterview(
                    id, interviewDateTime, interviewerName, round != null ? round : 1, notes);

            Map<String, Object> response = createSuccessResponse("Interview scheduled successfully", updated);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error scheduling interview: {}", e.getMessage(), e);
            return createErrorResponse("Failed to schedule interview: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Update interview feedback and assessment scores
     */
    @PostMapping("/employee/{id}/interview-feedback")
    public ResponseEntity<Map<String, Object>> updateEmployeeInterviewFeedback(
            @PathVariable Long id,
            @RequestBody Map<String, Object> feedbackData) {
        try {
            log.info("📝 Updating interview feedback for employee registration: {}", id);

            String feedback = (String) feedbackData.get("feedback");
            Integer technicalScore = (Integer) feedbackData.get("technicalScore");
            Integer communicationScore = (Integer) feedbackData.get("communicationScore");
            Integer overallScore = (Integer) feedbackData.get("overallScore");
            Boolean passed = (Boolean) feedbackData.get("passed");
            Boolean nextRound = (Boolean) feedbackData.get("nextRound");

            EmployeeRegistration updated = employeeRegistrationService.updateInterviewFeedback(
                    id, feedback, technicalScore, communicationScore, overallScore, passed, nextRound);

            Map<String, Object> response = createSuccessResponse("Interview feedback updated successfully", updated);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error updating interview feedback: {}", e.getMessage(), e);
            return createErrorResponse("Failed to update feedback: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ================================
    // DASHBOARD AND STATISTICS
    // ================================

    /**
     * Get registration dashboard statistics
     */
    @GetMapping("/dashboard/stats")
    public ResponseEntity<Map<String, Object>> getRegistrationDashboardStats() {
        try {
            log.info("📊 Get registration dashboard statistics");

            Map<String, Object> stats = new HashMap<>();
            
            // Data Entry Registration Stats
            Map<String, Object> dataEntryStats = dataEntryRegistrationService.getRegistrationStatistics();
            stats.put("dataEntry", dataEntryStats);
            
            // Employee Registration Stats
            Map<String, Object> employeeStats = employeeRegistrationService.getRegistrationStatistics();
            stats.put("employee", employeeStats);
            
            // Combined Stats
            stats.put("totalPendingReview", 
                ((Long) dataEntryStats.get("pendingCount")) + ((Long) employeeStats.get("pendingCount")));
            stats.put("totalApprovedToday", 
                ((Long) dataEntryStats.get("approvedTodayCount")) + ((Long) employeeStats.get("approvedTodayCount")));

            Map<String, Object> response = createSuccessResponse("Dashboard statistics retrieved successfully", stats);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting dashboard statistics: {}", e.getMessage(), e);
            return createErrorResponse("Failed to retrieve statistics: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get pending registrations requiring immediate attention
     */
    @GetMapping("/pending/urgent")
    public ResponseEntity<Map<String, Object>> getPendingUrgentRegistrations() {
        try {
            log.info("🚨 Get urgent pending registrations");

            Map<String, Object> urgentItems = new HashMap<>();
            
            // Data Entry registrations pending for more than 3 days
            List<DataEntryRegistration> urgentDataEntry = dataEntryRegistrationService.getPendingForDays(3);
            urgentItems.put("dataEntry", urgentDataEntry);
            
            // Employee registrations pending for more than 5 days
            List<EmployeeRegistration> urgentEmployee = employeeRegistrationService.getPendingForDays(5);
            urgentItems.put("employee", urgentEmployee);
            
            // Interview scheduled but not completed (overdue)
            List<DataEntryRegistration> overdueDataEntryInterviews = dataEntryRegistrationService.getOverdueInterviews();
            urgentItems.put("overdueDataEntryInterviews", overdueDataEntryInterviews);
            
            List<EmployeeRegistration> overdueEmployeeInterviews = employeeRegistrationService.getOverdueInterviews();
            urgentItems.put("overdueEmployeeInterviews", overdueEmployeeInterviews);

            Map<String, Object> response = createSuccessResponse("Urgent registrations retrieved successfully", urgentItems);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting urgent registrations: {}", e.getMessage(), e);
            return createErrorResponse("Failed to retrieve urgent items: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Bulk approve multiple registrations
     */
    @PostMapping("/bulk-approve")
    public ResponseEntity<Map<String, Object>> bulkApproveRegistrations(
            @RequestBody Map<String, Object> bulkData) {
        try {
            log.info("📦 Bulk approve registrations");

            @SuppressWarnings("unchecked")
            List<Long> dataEntryIds = (List<Long>) bulkData.get("dataEntryIds");
            @SuppressWarnings("unchecked")
            List<Long> employeeIds = (List<Long>) bulkData.get("employeeIds");
            String adminComments = (String) bulkData.get("adminComments");

            Map<String, Object> results = new HashMap<>();
            
            if (dataEntryIds != null && !dataEntryIds.isEmpty()) {
                List<DataEntryRegistration> approvedDataEntry = dataEntryRegistrationService
                        .bulkApprove(dataEntryIds, adminComments);
                results.put("approvedDataEntry", approvedDataEntry);
            }
            
            if (employeeIds != null && !employeeIds.isEmpty()) {
                List<EmployeeRegistration> approvedEmployee = employeeRegistrationService
                        .bulkApprove(employeeIds, adminComments);
                results.put("approvedEmployee", approvedEmployee);
            }

            Map<String, Object> response = createSuccessResponse("Bulk approval completed successfully", results);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error in bulk approval: {}", e.getMessage(), e);
            return createErrorResponse("Failed to complete bulk approval: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Export registrations to Excel
     */
    @GetMapping("/export")
    public ResponseEntity<Map<String, Object>> exportRegistrations(
            @RequestParam(required = false) String type, // "data-entry", "employee", or "all"
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate) {
        try {
            log.info("📤 Export registrations: type={}, status={}", type, status);

            byte[] excelData = employeeRegistrationService.exportRegistrations(type, status, fromDate, toDate);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Registrations exported successfully");
            response.put("filename", "registrations_export.xlsx");
            response.put("data", excelData);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error exporting registrations: {}", e.getMessage(), e);
            return createErrorResponse("Failed to export registrations: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Private helper methods

    private Map<String, Object> createSuccessResponse(String message, Object data) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", message);
        if (data != null) {
            response.put("data", data);
        }
        return response;
    }

    private ResponseEntity<Map<String, Object>> createErrorResponse(String message, HttpStatus status) {
        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("success", false);
        errorResponse.put("message", message);
        return ResponseEntity.status(status).body(errorResponse);
    }
}