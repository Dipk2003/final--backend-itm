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
@Table(name = "data_entry_registrations", indexes = {
    @Index(name = "idx_data_entry_email", columnList = "email"),
    @Index(name = "idx_data_entry_phone", columnList = "phone"),
    @Index(name = "idx_data_entry_status", columnList = "approval_status"),
    @Index(name = "idx_data_entry_created", columnList = "created_at")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DataEntryRegistration {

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

    // Data Entry Specific Skills
    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(EnumType.STRING)
    @CollectionTable(name = "data_entry_skills", joinColumns = @JoinColumn(name = "registration_id"))
    @Column(name = "skill")
    private Set<DataEntrySkill> skills;

    @Column(name = "typing_speed_wpm")
    private Integer typingSpeedWpm;

    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(EnumType.STRING)
    @CollectionTable(name = "data_entry_software_knowledge", joinColumns = @JoinColumn(name = "registration_id"))
    @Column(name = "software")
    private Set<SoftwareKnowledge> softwareKnowledge;

    // Work Preferences
    @Enumerated(EnumType.STRING)
    @Column(name = "preferred_shift")
    private WorkShift preferredShift;

    @Column(name = "available_hours_per_day")
    private Integer availableHoursPerDay;

    @Column(name = "can_work_weekends")
    @Builder.Default
    private Boolean canWorkWeekends = false;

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
    private User reviewedBy; // Admin who reviewed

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

    @Column(name = "assessment_score")
    private Integer assessmentScore; // Out of 100

    @Column(name = "interview_feedback", length = 1000)
    private String interviewFeedback;

    // Account Creation
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_account_id")
    private User userAccount; // Created after approval

    @Column(name = "account_created_at")
    private LocalDateTime accountCreatedAt;

    @Column(name = "first_login_at")
    private LocalDateTime firstLoginAt;

    // Reference/Referral
    @Column(name = "reference_source", length = 100)
    private String referenceSource; // How they heard about us

    @Column(name = "referral_code", length = 50)
    private String referralCode;

    // Additional Information
    @Column(name = "additional_info", length = 1000)
    private String additionalInfo;

    @Column(name = "resume_url")
    private String resumeUrl;

    @Column(name = "profile_photo_url")
    private String profilePhotoUrl;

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

    public enum DataEntrySkill {
        CATEGORY_MANAGEMENT, LOCATION_DATA_ENTRY, PRODUCT_IMAGE_EDITING,
        EXCEL_DATA_PROCESSING, DATABASE_MANAGEMENT, CONTENT_WRITING,
        IMAGE_OPTIMIZATION, DATA_VALIDATION, BULK_IMPORT_EXPORT,
        SEO_CONTENT_CREATION, PRODUCT_CATALOGING, VENDOR_DATA_VERIFICATION
    }

    public enum SoftwareKnowledge {
        MS_EXCEL, MS_WORD, GOOGLE_SHEETS, PHOTOSHOP, CANVA,
        DATA_ENTRY_SOFTWARE, CRM_SYSTEMS, DATABASE_TOOLS,
        IMAGE_EDITING_TOOLS, CONTENT_MANAGEMENT_SYSTEMS
    }

    public enum WorkShift {
        MORNING, AFTERNOON, EVENING, NIGHT, FLEXIBLE, ROTATIONAL
    }

    public enum ApprovalStatus {
        PENDING, UNDER_REVIEW, INTERVIEW_SCHEDULED, ASSESSMENT_PENDING,
        APPROVED, REJECTED, CANCELLED, ON_HOLD
    }

    public enum InterviewStatus {
        NOT_SCHEDULED, SCHEDULED, IN_PROGRESS, COMPLETED, 
        RESCHEDULED, CANCELLED, NO_SHOW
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

    public boolean hasSkill(DataEntrySkill skill) {
        return skills != null && skills.contains(skill);
    }

    public boolean knowsSoftware(SoftwareKnowledge software) {
        return softwareKnowledge != null && softwareKnowledge.contains(software);
    }

    public boolean isReadyForWork() {
        return isApproved() && userAccount != null && firstLoginAt != null;
    }

    public long getDaysSinceApplication() {
        if (appliedAt == null) return 0;
        return java.time.Duration.between(appliedAt, LocalDateTime.now()).toDays();
    }

    public long getDaysSinceApproval() {
        if (approvedAt == null) return 0;
        return java.time.Duration.between(approvedAt, LocalDateTime.now()).toDays();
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