package com.itech.itech_backend.modules.auth.service;

import com.itech.itech_backend.modules.core.model.User;
import com.itech.itech_backend.modules.core.repository.UserRepository;
import com.itech.itech_backend.modules.employee.model.DataEntryRegistration;
import com.itech.itech_backend.modules.employee.model.EmployeeRegistration;
import com.itech.itech_backend.modules.employee.repository.DataEntryRegistrationRepository;
import com.itech.itech_backend.modules.employee.repository.EmployeeRegistrationRepository;
import com.itech.itech_backend.modules.employee.entity.EmployeeProfile;
import com.itech.itech_backend.modules.employee.repository.EmployeeProfileRepository;
import com.itech.itech_backend.modules.auth.dto.LoginRequest;
import com.itech.itech_backend.modules.auth.dto.LoginResponse;
import com.itech.itech_backend.modules.auth.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class EnhancedAuthenticationService {

    private final UserRepository userRepository;
    private final EmployeeProfileRepository employeeProfileRepository;
    private final DataEntryRegistrationRepository dataEntryRegistrationRepository;
    private final EmployeeRegistrationRepository employeeRegistrationRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    /**
     * Enhanced login with approval gating
     */
    public LoginResponse authenticateWithApprovalCheck(LoginRequest loginRequest) {
        log.info("🔐 Enhanced authentication attempt for: {}", loginRequest.getEmail());

        // Find user
        User user = userRepository.findByEmail(loginRequest.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));

        // Check password
        if (!passwordEncoder.matches(loginRequest.getPassword(), user.getPassword())) {
            log.warn("❌ Invalid password for user: {}", loginRequest.getEmail());
            throw new IllegalArgumentException("Invalid email or password");
        }

        // Apply role-specific approval gating
        ApprovalCheckResult approvalCheck = checkApprovalStatus(user);
        
        if (!approvalCheck.isApproved()) {
            log.warn("⛔ Login blocked - approval required for user: {}", user.getEmail());
            return LoginResponse.builder()
                    .success(false)
                    .message(approvalCheck.getMessage())
                    .requiresApproval(true)
                    .approvalDetails(approvalCheck.getDetails())
                    .build();
        }

        // Check if user is active
        if (!user.getIsActive()) {
            log.warn("⛔ Login blocked - inactive user: {}", user.getEmail());
            throw new IllegalArgumentException("Account is inactive. Please contact administrator.");
        }

        // Generate JWT token
        String token = jwtUtil.generateToken(user.getEmail(), user.getRole().name());
        
        // Update last login
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);

        log.info("✅ Authentication successful for: {} ({})", user.getEmail(), user.getRole());

        return LoginResponse.builder()
                .success(true)
                .message("Login successful")
                .token(token)
                .user(mapUserDetails(user))
                .requiresApproval(false)
                .dashboardUrl(getDashboardUrl(user.getRole()))
                .build();
    }

    /**
     * Check approval status based on user role
     */
    private ApprovalCheckResult checkApprovalStatus(User user) {
        switch (user.getRole()) {
            case DATA_ENTRY:
                return checkDataEntryApproval(user);
            case EMPLOYEE:
            case MANAGER:
            case TEAM_LEAD:
            case HR:
                return checkEmployeeApproval(user);
            case ADMIN:
            case SUPER_ADMIN:
            case CTO:
                // Admin roles don't need approval gating
                return ApprovalCheckResult.approved();
            default:
                // For other roles (BUYER, VENDOR, SUPPORT), no approval gating needed
                return ApprovalCheckResult.approved();
        }
    }

    /**
     * Check Data Entry registration approval
     */
    private ApprovalCheckResult checkDataEntryApproval(User user) {
        Optional<DataEntryRegistration> registrationOpt = 
                dataEntryRegistrationRepository.findByUserAccount(user);

        if (registrationOpt.isEmpty()) {
            // User has DATA_ENTRY role but no registration record
            // This might be manually created admin account
            log.warn("🔍 DATA_ENTRY user without registration record: {}", user.getEmail());
            return ApprovalCheckResult.approved();
        }

        DataEntryRegistration registration = registrationOpt.get();
        
        switch (registration.getApprovalStatus()) {
            case APPROVED:
                return ApprovalCheckResult.approved();
            
            case PENDING:
                return ApprovalCheckResult.denied(
                    "Your Data Entry application is under review. Please wait for admin approval.",
                    createPendingDetails("DATA_ENTRY", registration.getAppliedAt(), null)
                );
            
            case INTERVIEW_SCHEDULED:
                return ApprovalCheckResult.denied(
                    String.format("Interview scheduled for %s. Please complete your interview first.", 
                                registration.getInterviewScheduled()),
                    createInterviewDetails(registration)
                );
            
            case ASSESSMENT_PENDING:
                return ApprovalCheckResult.denied(
                    "Interview completed. Assessment pending. You will be notified of the result.",
                    createAssessmentPendingDetails(registration)
                );
            
            case REJECTED:
                return ApprovalCheckResult.denied(
                    String.format("Application rejected. Reason: %s", 
                                registration.getRejectionReason()),
                    createRejectedDetails(registration)
                );
            
            default:
                return ApprovalCheckResult.denied(
                    "Application status unclear. Please contact HR.",
                    Map.of("status", registration.getApprovalStatus().name())
                );
        }
    }

    /**
     * Check Employee registration approval
     */
    private ApprovalCheckResult checkEmployeeApproval(User user) {
        // Check new registration system first
        Optional<EmployeeRegistration> newRegistrationOpt = 
                employeeRegistrationRepository.findByUserAccount(user);

        if (newRegistrationOpt.isPresent()) {
            return checkNewEmployeeRegistration(newRegistrationOpt.get());
        }

        // Fall back to old employee profile system
        Optional<EmployeeProfile> profileOpt = employeeProfileRepository.findByUser(user);
        
        if (profileOpt.isEmpty()) {
            log.warn("🔍 EMPLOYEE user without registration record: {}", user.getEmail());
            return ApprovalCheckResult.approved();
        }

        EmployeeProfile profile = profileOpt.get();
        
        switch (profile.getStatus()) {
            case ACTIVE:
            case CONFIRMED:
                return ApprovalCheckResult.approved();
            
            case INACTIVE:
                return ApprovalCheckResult.denied(
                    "Your employee application is under review. Please wait for admin approval.",
                    createPendingDetails("EMPLOYEE", profile.getCreatedAt(), profile.getDepartment())
                );
            
            case TERMINATED:
                return ApprovalCheckResult.denied(
                    "Employee registration rejected or terminated. Please contact HR.",
                    createRejectedDetails(profile)
                );
            
            default:
                return ApprovalCheckResult.denied(
                    "Employee status unclear. Please contact HR.",
                    Map.of("status", profile.getStatus().name())
                );
        }
    }

    /**
     * Check new employee registration system
     */
    private ApprovalCheckResult checkNewEmployeeRegistration(EmployeeRegistration registration) {
        switch (registration.getApprovalStatus()) {
            case APPROVED:
                return ApprovalCheckResult.approved();
            
            case PENDING:
                return ApprovalCheckResult.denied(
                    "Your employee application is under review. Please wait for admin approval.",
                    createPendingDetails("EMPLOYEE", registration.getAppliedAt(), 
                                       registration.getPosition().name())
                );
            
            case INTERVIEW_SCHEDULED:
                return ApprovalCheckResult.denied(
                    String.format("Interview scheduled for %s. Please complete your interview first.", 
                                registration.getInterviewScheduled()),
                    createInterviewDetails(registration)
                );
            
            case ASSESSMENT_PENDING:
                return ApprovalCheckResult.denied(
                    "Interview completed. Assessment pending. You will be notified of the result.",
                    createAssessmentPendingDetails(registration)
                );
            
            case REJECTED:
                return ApprovalCheckResult.denied(
                    String.format("Application rejected. Reason: %s", 
                                registration.getRejectionReason()),
                    createRejectedDetails(registration)
                );
            
            default:
                return ApprovalCheckResult.denied(
                    "Application status unclear. Please contact HR.",
                    Map.of("status", registration.getApprovalStatus().name())
                );
        }
    }

    /**
     * Create pending approval details
     */
    private Map<String, Object> createPendingDetails(String applicationType, 
                                                   LocalDateTime appliedAt, 
                                                   String additional) {
        Map<String, Object> details = new HashMap<>();
        details.put("applicationType", applicationType);
        details.put("appliedAt", appliedAt);
        details.put("status", "PENDING");
        details.put("message", "Application under review by admin team");
        
        if (additional != null) {
            details.put("additional", additional);
        }
        
        // Calculate days since application
        if (appliedAt != null) {
            long daysSince = java.time.temporal.ChronoUnit.DAYS.between(
                appliedAt.toLocalDate(), 
                LocalDateTime.now().toLocalDate()
            );
            details.put("daysSinceApplication", daysSince);
            
            if (daysSince > 7) {
                details.put("urgentNote", "Application pending for more than 7 days. Contact HR if needed.");
            }
        }
        
        return details;
    }

    /**
     * Create interview details
     */
    private Map<String, Object> createInterviewDetails(DataEntryRegistration registration) {
        Map<String, Object> details = new HashMap<>();
        details.put("applicationType", "DATA_ENTRY");
        details.put("status", "INTERVIEW_SCHEDULED");
        details.put("interviewDateTime", registration.getInterviewScheduled());
        details.put("interviewStatus", registration.getInterviewStatus());
        return details;
    }

    private Map<String, Object> createInterviewDetails(EmployeeRegistration registration) {
        Map<String, Object> details = new HashMap<>();
        details.put("applicationType", "EMPLOYEE");
        details.put("position", registration.getPosition().name());
        details.put("status", "INTERVIEW_SCHEDULED");
        details.put("interviewDateTime", registration.getInterviewScheduled());
        details.put("interviewStatus", registration.getInterviewStatus());
        return details;
    }

    /**
     * Create assessment pending details
     */
    private Map<String, Object> createAssessmentPendingDetails(DataEntryRegistration registration) {
        Map<String, Object> details = new HashMap<>();
        details.put("applicationType", "DATA_ENTRY");
        details.put("status", "ASSESSMENT_PENDING");
        details.put("interviewCompleted", registration.getInterviewCompleted());
        details.put("assessmentScore", registration.getAssessmentScore());
        return details;
    }

    private Map<String, Object> createAssessmentPendingDetails(EmployeeRegistration registration) {
        Map<String, Object> details = new HashMap<>();
        details.put("applicationType", "EMPLOYEE");
        details.put("position", registration.getPosition().name());
        details.put("status", "ASSESSMENT_PENDING");
        details.put("interviewCompleted", registration.getInterviewCompleted());
        details.put("technicalScore", registration.getTechnicalScore());
        details.put("behavioralScore", registration.getBehavioralScore());
        return details;
    }

    /**
     * Create rejected details
     */
    private Map<String, Object> createRejectedDetails(DataEntryRegistration registration) {
        Map<String, Object> details = new HashMap<>();
        details.put("applicationType", "DATA_ENTRY");
        details.put("status", "REJECTED");
        details.put("rejectionReason", registration.getRejectionReason());
        details.put("adminComments", registration.getAdminComments());
        return details;
    }

    private Map<String, Object> createRejectedDetails(EmployeeRegistration registration) {
        Map<String, Object> details = new HashMap<>();
        details.put("applicationType", "EMPLOYEE");
        details.put("position", registration.getPosition().name());
        details.put("status", "REJECTED");
        details.put("rejectionReason", registration.getRejectionReason());
        details.put("adminComments", registration.getAdminComments());
        return details;
    }

    private Map<String, Object> createRejectedDetails(EmployeeProfile profile) {
        Map<String, Object> details = new HashMap<>();
        details.put("applicationType", "EMPLOYEE");
        details.put("department", profile.getDepartment());
        details.put("status", "REJECTED");
        details.put("notes", profile.getNotes());
        return details;
    }

    /**
     * Get dashboard URL based on user role
     */
    private String getDashboardUrl(User.UserRole role) {
        return switch (role) {
            case BUYER -> "/buyer/dashboard";
            case VENDOR -> "/vendor/dashboard";
            case ADMIN, SUPER_ADMIN, CTO -> "/admin/dashboard";
            case SUPPORT -> "/support/dashboard";
            case DATA_ENTRY -> "/data-entry/dashboard";
            case EMPLOYEE -> "/employee/dashboard";
            case MANAGER -> "/manager/dashboard";
            case TEAM_LEAD -> "/team-lead/dashboard";
            case HR -> "/hr/dashboard";
        };
    }

    /**
     * Map user details for response
     */
    private Map<String, Object> mapUserDetails(User user) {
        Map<String, Object> userDetails = new HashMap<>();
        userDetails.put("id", user.getId());
        userDetails.put("name", user.getName());
        userDetails.put("email", user.getEmail());
        userDetails.put("phone", user.getPhone());
        userDetails.put("role", user.getRole().name());
        userDetails.put("isVerified", user.getIsVerified());
        userDetails.put("isActive", user.getIsActive());
        userDetails.put("city", user.getCity());
        userDetails.put("state", user.getState());
        return userDetails;
    }

    /**
     * Approval check result holder
     */
    private static class ApprovalCheckResult {
        private final boolean approved;
        private final String message;
        private final Map<String, Object> details;

        private ApprovalCheckResult(boolean approved, String message, Map<String, Object> details) {
            this.approved = approved;
            this.message = message;
            this.details = details;
        }

        public static ApprovalCheckResult approved() {
            return new ApprovalCheckResult(true, "Approved", Map.of());
        }

        public static ApprovalCheckResult denied(String message, Map<String, Object> details) {
            return new ApprovalCheckResult(false, message, details);
        }

        public boolean isApproved() { return approved; }
        public String getMessage() { return message; }
        public Map<String, Object> getDetails() { return details; }
    }
}