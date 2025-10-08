package com.itech.itech_backend.modules.employee.service;

import com.itech.itech_backend.modules.employee.dto.EmployeeRegistrationDto;
import com.itech.itech_backend.modules.employee.entity.EmployeeProfile;
import com.itech.itech_backend.modules.employee.entity.EmployeeProfile.EmployeeStatus;
import com.itech.itech_backend.modules.employee.entity.EmployeeProfile.EmployeeRole;
import com.itech.itech_backend.modules.employee.repository.EmployeeProfileRepository;
import com.itech.itech_backend.modules.core.model.User;
import com.itech.itech_backend.modules.core.repository.UserRepository;
import com.itech.itech_backend.modules.admin.repository.AdminsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class EmployeeRegistrationService {

    private final EmployeeProfileRepository employeeProfileRepository;
    private final UserRepository userRepository;
    private final AdminsRepository adminsRepository;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;

    /**
     * Register new employee (pending admin approval)
     */
    public Map<String, Object> registerEmployee(EmployeeRegistrationDto dto) {
        log.info("🧑‍💼 Processing employee registration for: {}", dto.getWorkEmail());

        // Check if employee already exists
        if (employeeProfileRepository.existsByWorkEmailIgnoreCase(dto.getWorkEmail())) {
            throw new IllegalArgumentException("Employee with this work email already exists");
        }

        if (employeeProfileRepository.existsByEmployeeCodeIgnoreCase(dto.getEmployeeCode())) {
            throw new IllegalArgumentException("Employee code already exists");
        }

        // Check if user already exists
        if (userRepository.existsByEmail(dto.getWorkEmail())) {
            throw new IllegalArgumentException("User with this email already exists");
        }

        // Create User entity first
        User user = User.builder()
                .name(dto.getFirstName() + " " + dto.getLastName())
                .email(dto.getWorkEmail())
                .phone(dto.getWorkPhone())
                .password(passwordEncoder.encode(dto.getPassword()))
                .role(User.UserRole.DATA_ENTRY) // Default role for employees
                .isVerified(false) // Not verified until admin approves
                .isActive(false) // Not active until admin approves
                .build();

        user = userRepository.save(user);

        // Create Employee Profile
        EmployeeProfile employee = EmployeeProfile.builder()
                .user(user)
                .employeeCode(dto.getEmployeeCode())
                .firstName(dto.getFirstName())
                .lastName(dto.getLastName())
                .middleName(dto.getMiddleName())
                .dateOfBirth(dto.getDateOfBirth())
                .gender(dto.getGender())
                .workEmail(dto.getWorkEmail())
                .workPhone(dto.getWorkPhone())
                .personalMobile(dto.getPersonalMobile())
                .personalEmail(dto.getPersonalEmail())
                .currentAddress(dto.getCurrentAddress())
                .permanentAddress(dto.getPermanentAddress())
                .city(dto.getCity())
                .state(dto.getState())
                .country(dto.getCountry())
                .postalCode(dto.getPostalCode())
                .department(dto.getDepartment())
                .designation(dto.getDesignation())
                .employeeType(dto.getEmployeeType())
                .status(EmployeeStatus.INACTIVE) // Inactive until approved
                .joiningDate(dto.getJoiningDate())
                .managerId(dto.getManagerId())
                .workLocation(dto.getWorkLocation())
                .floorCabin(dto.getFloorCabin())
                .emergencyContactName(dto.getEmergencyContactName())
                .emergencyContactRelation(dto.getEmergencyContactRelation())
                .emergencyContactPhone(dto.getEmergencyContactPhone())
                .skills(dto.getSkills())
                .qualification(dto.getQualification())
                .yearsOfExperience(dto.getYearsOfExperience())
                .panNumber(dto.getPanNumber())
                .aadhaarNumber(dto.getAadhaarNumber())
                .passportNumber(dto.getPassportNumber())
                .bankName(dto.getBankName())
                .accountNumber(dto.getAccountNumber())
                .ifscCode(dto.getIfscCode())
                .bio(dto.getBio())
                .notes("Registration Notes: " + dto.getRegistrationNotes())
                .roles(Set.of(EmployeeRole.EMPLOYEE))
                .isProfileComplete(false)
                .isDocumentsVerified(false)
                .build();

        employee = employeeProfileRepository.save(employee);

        // Send notification email to all admins
        sendAdminNotificationEmail(employee);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Registration successful! Your application is pending admin approval. You will receive an email once approved.");
        response.put("employeeId", employee.getId());
        response.put("employeeCode", employee.getEmployeeCode());
        response.put("status", "PENDING_APPROVAL");

        return response;
    }

    /**
     * Get pending employee approvals
     */
    public List<EmployeeProfile> getPendingEmployeeApprovals() {
        return employeeProfileRepository.findByStatus(EmployeeStatus.INACTIVE);
    }

    /**
     * Approve employee registration
     */
    public Map<String, Object> approveEmployee(Long employeeId) {
        EmployeeProfile employee = employeeProfileRepository.findById(employeeId)
                .orElseThrow(() -> new IllegalArgumentException("Employee not found"));

        // Update employee status
        employee.setStatus(EmployeeStatus.ACTIVE);
        employee.setIsDocumentsVerified(true);

        // Update user status
        User user = employee.getUser();
        if (user != null) {
            user.setIsActive(true);
            user.setIsVerified(true);
            userRepository.save(user);
        }

        employeeProfileRepository.save(employee);

        // Send approval email to employee
        sendApprovalEmail(employee);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Employee approved successfully");
        response.put("employeeId", employee.getId());
        response.put("employeeName", employee.getFullName());

        return response;
    }

    /**
     * Reject employee registration
     */
    public Map<String, Object> rejectEmployee(Long employeeId, String reason) {
        EmployeeProfile employee = employeeProfileRepository.findById(employeeId)
                .orElseThrow(() -> new IllegalArgumentException("Employee not found"));

        // Update notes with rejection reason
        String currentNotes = employee.getNotes() != null ? employee.getNotes() : "";
        employee.setNotes(currentNotes + "\n\nREJECTION REASON: " + reason + " (Date: " + LocalDateTime.now() + ")");
        
        // Keep employee as inactive but mark as rejected
        employee.setStatus(EmployeeStatus.TERMINATED);

        employeeProfileRepository.save(employee);

        // Send rejection email
        sendRejectionEmail(employee, reason);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Employee registration rejected");
        response.put("employeeId", employee.getId());
        response.put("reason", reason);

        return response;
    }

    /**
     * Get registration status
     */
    public Map<String, Object> getRegistrationStatus(String email) {
        EmployeeProfile employee = employeeProfileRepository.findByWorkEmail(email)
                .orElse(null);

        Map<String, Object> status = new HashMap<>();
        
        if (employee == null) {
            status.put("registered", false);
            status.put("message", "No registration found for this email");
            return status;
        }

        status.put("registered", true);
        status.put("employeeId", employee.getId());
        status.put("employeeCode", employee.getEmployeeCode());
        status.put("name", employee.getFullName());
        status.put("status", employee.getStatus().name());
        status.put("department", employee.getDepartment());
        status.put("designation", employee.getDesignation());
        status.put("registrationDate", employee.getCreatedAt());

        switch (employee.getStatus()) {
            case INACTIVE -> {
                status.put("message", "Registration pending admin approval");
                status.put("canLogin", false);
            }
            case ACTIVE, CONFIRMED -> {
                status.put("message", "Registration approved - you can now login");
                status.put("canLogin", true);
            }
            case TERMINATED -> {
                status.put("message", "Registration rejected");
                status.put("canLogin", false);
            }
            default -> {
                status.put("message", "Registration status: " + employee.getStatus());
                status.put("canLogin", false);
            }
        }

        return status;
    }

    /**
     * Resend approval request
     */
    public Map<String, Object> resendApprovalRequest(Long employeeId) {
        EmployeeProfile employee = employeeProfileRepository.findById(employeeId)
                .orElseThrow(() -> new IllegalArgumentException("Employee not found"));

        if (employee.getStatus() != EmployeeStatus.INACTIVE) {
            throw new IllegalArgumentException("Employee is not in pending approval status");
        }

        sendAdminNotificationEmail(employee);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Approval request sent to admins");

        return response;
    }

    /**
     * Send notification email to admins
     */
    private void sendAdminNotificationEmail(EmployeeProfile employee) {
        try {
            // Get all admin emails
            List<String> adminEmails = adminsRepository.findAllActiveAdminEmails();

            if (adminEmails.isEmpty()) {
                log.warn("⚠️ No admin emails found for employee approval notification");
                return;
            }

            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(adminEmails.toArray(new String[0]));
            message.setSubject("New Employee Registration - Approval Required");
            message.setText(String.format("""
                New Employee Registration Request
                
                Employee Details:
                Name: %s
                Employee Code: %s
                Email: %s
                Phone: %s
                Department: %s
                Designation: %s
                Joining Date: %s
                
                Please login to the admin portal to review and approve/reject this registration.
                
                Employee ID: %d
                """,
                employee.getFullName(),
                employee.getEmployeeCode(),
                employee.getWorkEmail(),
                employee.getWorkPhone(),
                employee.getDepartment(),
                employee.getDesignation(),
                employee.getJoiningDate(),
                employee.getId()
            ));

            mailSender.send(message);
            log.info("📧 Admin notification email sent for employee: {}", employee.getWorkEmail());
        } catch (Exception e) {
            log.error("❌ Failed to send admin notification email", e);
        }
    }

    /**
     * Send approval email to employee
     */
    private void sendApprovalEmail(EmployeeProfile employee) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(employee.getWorkEmail());
            message.setSubject("Employee Registration Approved - Welcome to Indian Trade Mart!");
            message.setText(String.format("""
                Dear %s,
                
                Congratulations! Your employee registration has been approved.
                
                Your Details:
                Employee Code: %s
                Department: %s
                Designation: %s
                
                You can now login to the employee portal using your work email and the password you set during registration.
                
                Login URL: [EMPLOYEE_PORTAL_URL]
                
                Welcome to the team!
                
                Best regards,
                Indian Trade Mart Admin Team
                """,
                employee.getFullName(),
                employee.getEmployeeCode(),
                employee.getDepartment(),
                employee.getDesignation()
            ));

            mailSender.send(message);
            log.info("📧 Approval email sent to employee: {}", employee.getWorkEmail());
        } catch (Exception e) {
            log.error("❌ Failed to send approval email", e);
        }
    }

    /**
     * Send rejection email to employee
     */
    private void sendRejectionEmail(EmployeeProfile employee, String reason) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(employee.getWorkEmail());
            message.setSubject("Employee Registration - Update Required");
            message.setText(String.format("""
                Dear %s,
                
                Thank you for your interest in joining Indian Trade Mart as an employee.
                
                After reviewing your application, we need some additional information or corrections:
                
                %s
                
                Please contact our HR team for further assistance or to resubmit your application.
                
                Your Application Details:
                Employee Code: %s
                Department: %s
                Designation: %s
                
                Best regards,
                Indian Trade Mart HR Team
                """,
                employee.getFullName(),
                reason,
                employee.getEmployeeCode(),
                employee.getDepartment(),
                employee.getDesignation()
            ));

            mailSender.send(message);
            log.info("📧 Rejection email sent to employee: {}", employee.getWorkEmail());
        } catch (Exception e) {
            log.error("❌ Failed to send rejection email", e);
        }
    }
}