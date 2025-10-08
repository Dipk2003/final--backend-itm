package com.itech.itech_backend.modules.employee.service;

import com.itech.itech_backend.modules.employee.model.DataEntryRegistration;
import com.itech.itech_backend.modules.employee.repository.DataEntryRegistrationRepository;
import com.itech.itech_backend.modules.core.model.User;
import com.itech.itech_backend.modules.core.repository.UserRepository;
import com.itech.itech_backend.modules.shared.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class DataEntryRegistrationService {

    private final DataEntryRegistrationRepository dataEntryRegistrationRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;

    /**
     * Create new data entry registration
     */
    public DataEntryRegistration createRegistration(DataEntryRegistration registration) {
        log.info("📝 Creating data entry registration for: {}", registration.getEmail());

        // Check for duplicates
        if (dataEntryRegistrationRepository.existsByEmail(registration.getEmail())) {
            throw new IllegalArgumentException("Email already registered");
        }
        if (dataEntryRegistrationRepository.existsByPhone(registration.getPhone())) {
            throw new IllegalArgumentException("Phone number already registered");
        }

        // Set application timestamp
        registration.setAppliedAt(LocalDateTime.now());
        registration.setApprovalStatus(DataEntryRegistration.ApprovalStatus.PENDING);

        DataEntryRegistration saved = dataEntryRegistrationRepository.save(registration);

        // Send acknowledgment email
        sendApplicationAcknowledgmentEmail(saved);

        log.info("✅ Data entry registration created with ID: {}", saved.getId());
        return saved;
    }

    /**
     * Get registration by ID
     */
    public DataEntryRegistration getRegistrationById(Long id) {
        return dataEntryRegistrationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Registration not found with ID: " + id));
    }

    /**
     * Get registrations with filters
     */
    public Page<DataEntryRegistration> getRegistrationsWithFilters(
            Pageable pageable,
            DataEntryRegistration.ApprovalStatus status,
            String search,
            String city,
            String state) {
        return dataEntryRegistrationRepository.findWithFilters(status, search, city, state, pageable);
    }

    /**
     * Approve registration and create user account
     */
    public DataEntryRegistration approveRegistration(Long id, String adminComments, 
                                                   String employeeId, String temporaryPassword) {
        log.info("✅ Approving data entry registration: {}", id);

        DataEntryRegistration registration = getRegistrationById(id);
        
        if (registration.isApproved()) {
            throw new IllegalArgumentException("Registration already approved");
        }

        // Update approval status
        registration.setApprovalStatus(DataEntryRegistration.ApprovalStatus.APPROVED);
        registration.setApprovedAt(LocalDateTime.now());
        registration.setAdminComments(adminComments);

        // Generate temporary password if not provided
        if (temporaryPassword == null || temporaryPassword.trim().isEmpty()) {
            temporaryPassword = generateTemporaryPassword();
        }

        // Create user account
        User userAccount = createUserAccount(registration, employeeId, temporaryPassword);
        registration.setUserAccount(userAccount);
        registration.setAccountCreatedAt(LocalDateTime.now());

        DataEntryRegistration approved = dataEntryRegistrationRepository.save(registration);

        // Send approval email with credentials
        sendApprovalEmail(approved, temporaryPassword);

        log.info("✅ Data entry registration approved and account created: {}", userAccount.getEmail());
        return approved;
    }

    /**
     * Reject registration
     */
    public DataEntryRegistration rejectRegistration(Long id, String rejectionReason, String adminComments) {
        log.info("❌ Rejecting data entry registration: {}", id);

        DataEntryRegistration registration = getRegistrationById(id);
        
        if (registration.isRejected()) {
            throw new IllegalArgumentException("Registration already rejected");
        }

        registration.setApprovalStatus(DataEntryRegistration.ApprovalStatus.REJECTED);
        registration.setRejectionReason(rejectionReason);
        registration.setAdminComments(adminComments);

        DataEntryRegistration rejected = dataEntryRegistrationRepository.save(registration);

        // Send rejection email
        sendRejectionEmail(rejected);

        log.info("❌ Data entry registration rejected: {}", id);
        return rejected;
    }

    /**
     * Schedule interview
     */
    public DataEntryRegistration scheduleInterview(Long id, LocalDateTime interviewDateTime, 
                                                 String interviewerName, String notes) {
        log.info("📅 Scheduling interview for data entry registration: {}", id);

        DataEntryRegistration registration = getRegistrationById(id);
        
        registration.setApprovalStatus(DataEntryRegistration.ApprovalStatus.INTERVIEW_SCHEDULED);
        registration.setInterviewScheduled(interviewDateTime);
        registration.setInterviewStatus(DataEntryRegistration.InterviewStatus.SCHEDULED);
        
        if (notes != null) {
            registration.setAdminComments(notes);
        }

        DataEntryRegistration updated = dataEntryRegistrationRepository.save(registration);

        // Send interview invitation email
        sendInterviewInvitationEmail(updated, interviewerName);

        log.info("📅 Interview scheduled for: {} at {}", registration.getEmail(), interviewDateTime);
        return updated;
    }

    /**
     * Update interview feedback
     */
    public DataEntryRegistration updateInterviewFeedback(Long id, String feedback, 
                                                        Integer assessmentScore, Boolean passed) {
        log.info("📝 Updating interview feedback for: {}", id);

        DataEntryRegistration registration = getRegistrationById(id);
        
        registration.setInterviewStatus(DataEntryRegistration.InterviewStatus.COMPLETED);
        registration.setInterviewCompleted(LocalDateTime.now());
        registration.setInterviewFeedback(feedback);
        registration.setAssessmentScore(assessmentScore);

        if (passed != null && passed) {
            registration.setApprovalStatus(DataEntryRegistration.ApprovalStatus.ASSESSMENT_PENDING);
        } else if (passed != null && !passed) {
            registration.setApprovalStatus(DataEntryRegistration.ApprovalStatus.REJECTED);
            registration.setRejectionReason("Did not pass interview assessment");
        }

        DataEntryRegistration updated = dataEntryRegistrationRepository.save(registration);

        log.info("📝 Interview feedback updated for: {}", registration.getEmail());
        return updated;
    }

    /**
     * Get registrations pending for specified days
     */
    public List<DataEntryRegistration> getPendingForDays(int days) {
        LocalDateTime cutoffDate = LocalDateTime.now().minusDays(days);
        return dataEntryRegistrationRepository.findPendingOlderThan(cutoffDate);
    }

    /**
     * Get overdue interviews
     */
    public List<DataEntryRegistration> getOverdueInterviews() {
        return dataEntryRegistrationRepository.findOverdueInterviews(LocalDateTime.now());
    }

    /**
     * Bulk approve registrations
     */
    public List<DataEntryRegistration> bulkApprove(List<Long> registrationIds, String adminComments) {
        log.info("📦 Bulk approving {} data entry registrations", registrationIds.size());

        return registrationIds.stream()
                .map(id -> {
                    try {
                        return approveRegistration(id, adminComments, null, null);
                    } catch (Exception e) {
                        log.error("❌ Failed to approve registration {}: {}", id, e.getMessage());
                        return null;
                    }
                })
                .filter(reg -> reg != null)
                .toList();
    }

    /**
     * Get registration statistics
     */
    public Map<String, Object> getRegistrationStatistics() {
        Object[] stats = dataEntryRegistrationRepository.getStatistics();
        
        Map<String, Object> result = new HashMap<>();
        if (stats != null && stats.length > 0) {
            result.put("totalCount", stats[0]);
            result.put("pendingCount", stats[1]);
            result.put("approvedCount", stats[2]);
            result.put("rejectedCount", stats[3]);
            result.put("interviewScheduledCount", stats[4]);
        }

        result.put("approvedTodayCount", dataEntryRegistrationRepository.countApprovedToday());
        result.put("overdueInterviews", getOverdueInterviews().size());
        result.put("urgentPending", getPendingForDays(3).size());

        return result;
    }

    /**
     * Export registrations to Excel
     */
    public byte[] exportToExcel(DataEntryRegistration.ApprovalStatus status, 
                               String fromDate, String toDate) {
        // Implementation for Excel export
        // This would use Apache POI to create Excel file
        log.info("📤 Exporting data entry registrations to Excel");
        
        List<DataEntryRegistration> registrations;
        if (status != null) {
            registrations = dataEntryRegistrationRepository.findByApprovalStatus(status);
        } else {
            registrations = dataEntryRegistrationRepository.findAll();
        }

        // TODO: Implement Excel generation using Apache POI
        return new byte[0]; // Placeholder
    }

    /**
     * Bulk import registrations from Excel
     */
    public Map<String, Object> bulkImportFromExcel(MultipartFile file) {
        log.info("📁 Bulk importing data entry registrations from Excel");

        Map<String, Object> result = new HashMap<>();
        result.put("success", false);
        result.put("message", "Bulk import not yet implemented");
        result.put("imported", 0);
        result.put("failed", 0);

        // TODO: Implement Excel parsing and bulk registration creation
        return result;
    }

    // Private helper methods

    private User createUserAccount(DataEntryRegistration registration, String employeeId, String temporaryPassword) {
        User user = User.builder()
                .name(registration.getDisplayName())
                .email(registration.getEmail())
                .phone(registration.getPhone())
                .password(passwordEncoder.encode(temporaryPassword))
                .role(User.UserRole.DATA_ENTRY)
                .isVerified(true) // Approved registrations are pre-verified
                .isActive(true)
                .address(registration.getCurrentAddress())
                .city(registration.getCity())
                .state(registration.getState())
                .pincode(registration.getPincode())
                .country(registration.getCountry())
                .createdAt(LocalDateTime.now())
                .build();

        return userRepository.save(user);
    }

    private String generateTemporaryPassword() {
        return "DE" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private void sendApplicationAcknowledgmentEmail(DataEntryRegistration registration) {
        try {
            String subject = "Data Entry Application Received - ITM Platform";
            String body = String.format(
                "Dear %s,\n\n" +
                "Thank you for applying for the Data Entry position at ITM Platform.\n\n" +
                "Your application has been received and is under review. " +
                "Our HR team will contact you within 3-5 business days.\n\n" +
                "Application ID: %d\n" +
                "Applied Date: %s\n\n" +
                "Best regards,\n" +
                "ITM Platform HR Team",
                registration.getDisplayName(),
                registration.getId(),
                registration.getAppliedAt().toLocalDate()
            );

            emailService.sendEmail(registration.getEmail(), subject, body);
        } catch (Exception e) {
            log.error("❌ Failed to send acknowledgment email to: {}", registration.getEmail(), e);
        }
    }

    private void sendApprovalEmail(DataEntryRegistration registration, String temporaryPassword) {
        try {
            String subject = "Congratulations! Data Entry Application Approved - ITM Platform";
            String body = String.format(
                "Dear %s,\n\n" +
                "Congratulations! Your application for Data Entry position has been approved.\n\n" +
                "Your login credentials:\n" +
                "Email: %s\n" +
                "Temporary Password: %s\n\n" +
                "Please login at: https://itm-platform.com/auth/data-entry/login\n" +
                "IMPORTANT: Change your password after first login.\n\n" +
                "You can now access the Data Entry dashboard to manage:\n" +
                "- Categories and Sub-categories\n" +
                "- Location data (Cities, States, Pincodes)\n" +
                "- Product images and content\n\n" +
                "Welcome to the ITM Platform team!\n\n" +
                "Best regards,\n" +
                "ITM Platform HR Team",
                registration.getDisplayName(),
                registration.getEmail(),
                temporaryPassword
            );

            emailService.sendEmail(registration.getEmail(), subject, body);
        } catch (Exception e) {
            log.error("❌ Failed to send approval email to: {}", registration.getEmail(), e);
        }
    }

    private void sendRejectionEmail(DataEntryRegistration registration) {
        try {
            String subject = "Data Entry Application Update - ITM Platform";
            String body = String.format(
                "Dear %s,\n\n" +
                "Thank you for your interest in the Data Entry position at ITM Platform.\n\n" +
                "After careful consideration, we have decided not to proceed with your application at this time.\n\n" +
                "Reason: %s\n\n" +
                "We encourage you to apply for future openings that match your skills and experience.\n\n" +
                "Best regards,\n" +
                "ITM Platform HR Team",
                registration.getDisplayName(),
                registration.getRejectionReason()
            );

            emailService.sendEmail(registration.getEmail(), subject, body);
        } catch (Exception e) {
            log.error("❌ Failed to send rejection email to: {}", registration.getEmail(), e);
        }
    }

    private void sendInterviewInvitationEmail(DataEntryRegistration registration, String interviewerName) {
        try {
            String subject = "Interview Invitation - Data Entry Position - ITM Platform";
            String body = String.format(
                "Dear %s,\n\n" +
                "Congratulations! Your application has been shortlisted for the Data Entry position.\n\n" +
                "Interview Details:\n" +
                "Date & Time: %s\n" +
                "Interviewer: %s\n" +
                "Mode: Video Call (link will be shared separately)\n\n" +
                "Please confirm your attendance by replying to this email.\n\n" +
                "Best regards,\n" +
                "ITM Platform HR Team",
                registration.getDisplayName(),
                registration.getInterviewScheduled(),
                interviewerName
            );

            emailService.sendEmail(registration.getEmail(), subject, body);
        } catch (Exception e) {
            log.error("❌ Failed to send interview invitation to: {}", registration.getEmail(), e);
        }
    }
}