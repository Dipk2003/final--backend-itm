package com.itech.itech_backend.modules.employee.model;

import com.itech.itech_backend.modules.core.model.User;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

@Entity
@Table(name = "employee_registrations", indexes = {
    @Index(name = "idx_employee_email", columnList = "email"),
    @Index(name = "idx_employee_phone", columnList = "phone"),
    @Index(name = "idx_employee_status", columnList = "approval_status"),
    @Index(name = "idx_employee_dept", columnList = "department"),
    @Index(name = "idx_employee_role", columnList = "employee_role"),
    @Index(name = "idx_employee_created", columnList = "created_at")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeRegistration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Personal Information
    @NotBlank(message = "First name is required")
    @Size(min = 2, max = 50)
    @Column(nullable = false, length = 50)
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(min = 2, max = 50)
    @Column(nullable = false, length = 50)
    private String lastName;

    @Size(max = 50)
    @Column(length = 50)
    private String middleName;

    @Email(message = "Please provide a valid email")
    @NotBlank(message = "Email is required")
    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Pattern(regexp = "^[+]?[0-9]{10,15}$", message = "Please provide a valid phone number")
    @NotBlank(message = "Phone number is required")
    @Column(nullable = false, unique = true, length = 20)
    private String phone;

    @Past(message = "Date of birth must be in the past")
    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Enumerated(EnumType.STRING)
    private Gender gender;

    // Address Information
    @NotBlank(message = "Current address is required")
    @Column(nullable = false, columnDefinition = "TEXT")
    private String currentAddress;

    @Column(columnDefinition = "TEXT")
    private String permanentAddress;

    @NotBlank(message = "City is required")
    @Column(nullable = false, length = 100)
    private String city;

    @NotBlank(message = "State is required")
    @Column(nullable = false, length = 100)
    private String state;

    @Size(max = 100)
    @Column(length = 100)
    private String country = "India";

    @Pattern(regexp = "^[0-9]{6}$", message = "Please provide a valid 6-digit pincode")
    @NotBlank(message = "Pincode is required")
    @Column(nullable = false, length = 10)
    private String pincode;

    // Professional Information
    @NotBlank(message = "Highest qualification is required")
    @Column(nullable = false, length = 200)
    private String qualification;

    @Min(value = 0, message = "Experience cannot be negative")
    @Max(value = 50, message = "Experience cannot exceed 50 years")
    @Column(name = "total_experience_years")
    private Integer totalExperienceYears = 0;

    @Column(name = "previous_company", length = 200)
    private String previousCompany;

    @Column(name = "previous_role", length = 100)
    private String previousRole;

    // Job Application Details
    @NotNull(message = "Department is required")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Department department;

    @NotNull(message = "Employee role is required")
    @Enumerated(EnumType.STRING)
    @Column(name = "employee_role", nullable = false)
    private EmployeeRole employeeRole;

    @Enumerated(EnumType.STRING)
    @Column(name = "employment_type")
    @Builder.Default
    private EmploymentType employmentType = EmploymentType.FULL_TIME;

    @NotNull(message = "Expected salary is required")
    @Min(value = 10000, message = "Expected salary must be at least ₹10,000")
    @Column(name = "expected_salary", nullable = false)
    private Integer expectedSalary;

    @Column(name = "notice_period_days")
    @Builder.Default
    private Integer noticePeriodDays = 30;

    @Column(name = "can_join_immediately")
    @Builder.Default
    private Boolean canJoinImmediately = false;

    @Column(name = "preferred_joining_date")
    private LocalDate preferredJoiningDate;

    // Role-specific Skills and Experience
    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(EnumType.STRING)
    @CollectionTable(name = "employee_skills", joinColumns = @JoinColumn(name = "registration_id"))
    @Column(name = "skill")
    private Set<EmployeeSkill> skills;

    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(EnumType.STRING)
    @CollectionTable(name = "employee_certifications", joinColumns = @JoinColumn(name = "registration_id"))
    @Column(name = "certification")
    private Set<Certification> certifications;

    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(EnumType.STRING)
    @CollectionTable(name = "employee_languages", joinColumns = @JoinColumn(name = "registration_id"))
    @Column(name = "language")
    private Set<Language> languages;

    @Column(name = "english_proficiency")
    @Enumerated(EnumType.STRING)
    private ProficiencyLevel englishProficiency;

    @Column(name = "hindi_proficiency")
    @Enumerated(EnumType.STRING)
    private ProficiencyLevel hindiProficiency;

    // Work Preferences
    @Enumerated(EnumType.STRING)
    @Column(name = "preferred_shift")
    private WorkShift preferredShift;

    @Column(name = "available_hours_per_day")
    private Integer availableHoursPerDay;

    @Column(name = "can_work_weekends")
    @Builder.Default
    private Boolean canWorkWeekends = false;

    @Column(name = "remote_work_preference")
    @Enumerated(EnumType.STRING)
    private RemoteWorkPreference remoteWorkPreference;

    // Emergency Contact
    @Size(max = 100)
    @Column(name = "emergency_contact_name", length = 100)
    private String emergencyContactName;

    @Size(max = 50)
    @Column(name = "emergency_contact_relation", length = 50)
    private String emergencyContactRelation;

    @Pattern(regexp = "^[+]?[0-9]{10,15}$", message = "Please provide a valid emergency contact number")
    @Column(name = "emergency_contact_phone", length = 20)
    private String emergencyContactPhone;

    // Documents
    @Pattern(regexp = "^[A-Z]{5}[0-9]{4}[A-Z]{1}$", message = "Please provide a valid PAN number")
    @Column(name = "pan_number", length = 10)
    private String panNumber;

    @Pattern(regexp = "^[0-9]{12}$", message = "Please provide a valid 12-digit Aadhaar number")
    @Column(name = "aadhaar_number", length = 12)
    private String aadhaarNumber;

    // Bank Details (for salary)
    @Column(name = "bank_name", length = 100)
    private String bankName;

    @Column(name = "account_number", length = 30)
    private String accountNumber;

    @Column(name = "ifsc_code", length = 11)
    private String ifscCode;

    // Application Status
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private ApprovalStatus approvalStatus = ApprovalStatus.PENDING;

    @Column(name = "applied_at")
    private LocalDateTime appliedAt;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy; // Admin/HR who reviewed

    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    @Column(name = "admin_comments", length = 1000)
    private String adminComments;

    // Interview & Assessment
    @Column(name = "interview_scheduled")
    private LocalDateTime interviewScheduled;

    @Column(name = "interview_completed")
    private LocalDateTime interviewCompleted;

    @Enumerated(EnumType.STRING)
    @Column(name = "interview_status")
    private InterviewStatus interviewStatus;

    @Column(name = "interview_round")
    @Builder.Default
    private Integer interviewRound = 1;

    @Column(name = "technical_assessment_score")
    private Integer technicalAssessmentScore; // Out of 100

    @Column(name = "communication_score")
    private Integer communicationScore; // Out of 100

    @Column(name = "overall_score")
    private Integer overallScore; // Out of 100

    @Column(name = "interview_feedback", length = 1000)
    private String interviewFeedback;

    @Column(name = "interviewer_name", length = 100)
    private String interviewerName;

    // Account Creation
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_account_id")
    private User userAccount; // Created after approval

    @Column(name = "employee_id")
    private String employeeId; // Company employee ID

    @Column(name = "account_created_at")
    private LocalDateTime accountCreatedAt;

    @Column(name = "first_login_at")
    private LocalDateTime firstLoginAt;

    @Column(name = "training_completed")
    @Builder.Default
    private Boolean trainingCompleted = false;

    @Column(name = "training_completed_at")
    private LocalDateTime trainingCompletedAt;

    // Reference/Referral
    @Column(name = "reference_source", length = 100)
    private String referenceSource; // How they heard about us

    @Column(name = "referral_code", length = 50)
    private String referralCode;

    @Column(name = "referral_employee_id", length = 50)
    private String referralEmployeeId; // If referred by existing employee

    // Additional Information
    @Column(name = "additional_info", length = 1000)
    private String additionalInfo;

    @Column(name = "resume_url")
    private String resumeUrl;

    @Column(name = "profile_photo_url")
    private String profilePhotoUrl;

    @Column(name = "portfolio_url")
    private String portfolioUrl;

    @Column(name = "linkedin_url")
    private String linkedinUrl;

    // Audit Fields
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    // Enums
    public enum Gender {
        MALE, FEMALE, OTHER, PREFER_NOT_TO_SAY
    }

    public enum Department {
        CUSTOMER_SUPPORT, TECHNICAL_SUPPORT, SALES, MARKETING,
        HUMAN_RESOURCES, FINANCE, OPERATIONS, BUSINESS_DEVELOPMENT,
        QUALITY_ASSURANCE, CONTENT, DESIGN, LEGAL, ADMIN
    }

    public enum EmployeeRole {
        // Customer Support Roles
        CUSTOMER_SUPPORT_EXECUTIVE, SENIOR_CUSTOMER_SUPPORT_EXECUTIVE,
        CUSTOMER_SUPPORT_LEAD, CUSTOMER_SUPPORT_MANAGER,
        
        // Technical Support Roles
        TECHNICAL_SUPPORT_EXECUTIVE, SENIOR_TECHNICAL_SUPPORT_EXECUTIVE,
        TECHNICAL_SUPPORT_LEAD, TECHNICAL_SUPPORT_MANAGER,
        
        // Call Center Roles
        CALL_CENTER_EXECUTIVE, SENIOR_CALL_CENTER_EXECUTIVE,
        CALL_CENTER_SUPERVISOR, CALL_CENTER_MANAGER,
        
        // Sales Roles
        SALES_EXECUTIVE, SENIOR_SALES_EXECUTIVE, SALES_MANAGER,
        BUSINESS_DEVELOPMENT_EXECUTIVE, ACCOUNT_MANAGER,
        
        // Other Support Roles
        CHAT_SUPPORT_AGENT, EMAIL_SUPPORT_AGENT, SOCIAL_MEDIA_SUPPORT,
        ESCALATION_SPECIALIST, QUALITY_ANALYST, TRAINING_SPECIALIST,
        
        // Administrative Roles
        ADMIN_EXECUTIVE, HR_EXECUTIVE, FINANCE_EXECUTIVE,
        OPERATIONS_EXECUTIVE, CONTENT_MODERATOR
    }

    public enum EmploymentType {
        FULL_TIME, PART_TIME, CONTRACT, INTERN, FREELANCER, CONSULTANT
    }

    public enum EmployeeSkill {
        // Technical Skills
        CRM_SOFTWARE, TICKETING_SYSTEMS, CHAT_PLATFORMS, EMAIL_MANAGEMENT,
        DATABASE_MANAGEMENT, BASIC_TROUBLESHOOTING, PRODUCT_KNOWLEDGE,
        
        // Communication Skills
        ENGLISH_COMMUNICATION, HINDI_COMMUNICATION, MULTILINGUAL_SUPPORT,
        WRITTEN_COMMUNICATION, VERBAL_COMMUNICATION, PRESENTATION_SKILLS,
        
        // Customer Service Skills
        CUSTOMER_HANDLING, COMPLAINT_RESOLUTION, ESCALATION_MANAGEMENT,
        SALES_SUPPORT, LEAD_QUALIFICATION, FOLLOW_UP_MANAGEMENT,
        
        // Technical Skills
        MS_OFFICE, GOOGLE_WORKSPACE, SOCIAL_MEDIA_MANAGEMENT,
        CONTENT_CREATION, DATA_ANALYSIS, REPORTING
    }

    public enum Certification {
        CUSTOMER_SERVICE_CERTIFICATION, TECHNICAL_SUPPORT_CERTIFICATION,
        CRM_CERTIFICATION, QUALITY_CERTIFICATION, SALES_CERTIFICATION,
        COMMUNICATION_SKILLS_CERTIFICATION, COMPUTER_CERTIFICATION
    }

    public enum Language {
        ENGLISH, HINDI, PUNJABI, GUJARATI, MARATHI, BENGALI, TAMIL,
        TELUGU, KANNADA, MALAYALAM, URDU, ODIA, ASSAMESE
    }

    public enum ProficiencyLevel {
        BASIC, INTERMEDIATE, ADVANCED, EXPERT, NATIVE
    }

    public enum WorkShift {
        MORNING, AFTERNOON, EVENING, NIGHT, FLEXIBLE, ROTATIONAL, US_SHIFT, UK_SHIFT
    }

    public enum RemoteWorkPreference {
        OFFICE_ONLY, REMOTE_ONLY, HYBRID, FLEXIBLE
    }

    public enum ApprovalStatus {
        PENDING, UNDER_REVIEW, INTERVIEW_SCHEDULED, ASSESSMENT_PENDING,
        BACKGROUND_VERIFICATION, APPROVED, REJECTED, CANCELLED, ON_HOLD,
        OFFER_EXTENDED, OFFER_ACCEPTED, JOINING_PENDING
    }

    public enum InterviewStatus {
        NOT_SCHEDULED, SCHEDULED, IN_PROGRESS, COMPLETED, 
        RESCHEDULED, CANCELLED, NO_SHOW, PASSED, FAILED
    }

    // Utility Methods
    public String getFullName() {
        StringBuilder fullName = new StringBuilder();
        fullName.append(firstName);
        if (middleName != null && !middleName.trim().isEmpty()) {
            fullName.append(" ").append(middleName);
        }
        fullName.append(" ").append(lastName);
        return fullName.toString();
    }

    public String getDisplayName() {
        return firstName + " " + lastName;
    }

    public boolean isPending() {
        return approvalStatus == ApprovalStatus.PENDING;
    }

    public boolean isApproved() {
        return approvalStatus == ApprovalStatus.APPROVED;
    }

    public boolean isRejected() {
        return approvalStatus == ApprovalStatus.REJECTED;
    }

    public boolean hasSkill(EmployeeSkill skill) {
        return skills != null && skills.contains(skill);
    }

    public boolean hasCertification(Certification certification) {
        return certifications != null && certifications.contains(certification);
    }

    public boolean speaksLanguage(Language language) {
        return languages != null && languages.contains(language);
    }

    public boolean isCustomerSupport() {
        return department == Department.CUSTOMER_SUPPORT || 
               department == Department.TECHNICAL_SUPPORT ||
               employeeRole.name().contains("CUSTOMER_SUPPORT") ||
               employeeRole.name().contains("TECHNICAL_SUPPORT") ||
               employeeRole.name().contains("CALL_CENTER");
    }

    public boolean isReadyForWork() {
        return isApproved() && userAccount != null && 
               firstLoginAt != null && trainingCompleted;
    }

    public long getDaysSinceApplication() {
        if (appliedAt == null) return 0;
        return java.time.Duration.between(appliedAt, LocalDateTime.now()).toDays();
    }

    public long getDaysSinceApproval() {
        if (approvedAt == null) return 0;
        return java.time.Duration.between(approvedAt, LocalDateTime.now()).toDays();
    }

    public String getRoleDisplayName() {
        return employeeRole.name().replace("_", " ").toLowerCase();
    }

    public String getDepartmentDisplayName() {
        return department.name().replace("_", " ").toLowerCase();
    }

    @PrePersist
    protected void onCreate() {
        if (appliedAt == null) {
            appliedAt = LocalDateTime.now();
        }
        if (totalExperienceYears == null) {
            totalExperienceYears = 0;
        }
        if (canWorkWeekends == null) {
            canWorkWeekends = false;
        }
        if (canJoinImmediately == null) {
            canJoinImmediately = false;
        }
        if (noticePeriodDays == null) {
            noticePeriodDays = 30;
        }
        if (interviewRound == null) {
            interviewRound = 1;
        }
        if (trainingCompleted == null) {
            trainingCompleted = false;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        // Auto-set review timestamps
        if (approvalStatus == ApprovalStatus.UNDER_REVIEW && reviewedAt == null) {
            reviewedAt = LocalDateTime.now();
        }
        
        if (approvalStatus == ApprovalStatus.APPROVED && approvedAt == null) {
            approvedAt = LocalDateTime.now();
        }
    }
}