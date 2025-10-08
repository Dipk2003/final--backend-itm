package com.itech.itech_backend.modules.employee.dto;

import com.itech.itech_backend.modules.employee.entity.EmployeeProfile.Gender;
import com.itech.itech_backend.modules.employee.entity.EmployeeProfile.EmployeeType;
import jakarta.validation.constraints.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeRegistrationDto {

    // Personal Information
    @NotBlank(message = "First name is required")
    @Size(min = 2, max = 50, message = "First name must be between 2 and 50 characters")
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(min = 2, max = 50, message = "Last name must be between 2 and 50 characters")
    private String lastName;

    @Size(max = 50, message = "Middle name must not exceed 50 characters")
    private String middleName;

    @Past(message = "Date of birth must be in the past")
    private LocalDate dateOfBirth;

    private Gender gender;

    // Contact Information
    @Email(message = "Please provide a valid work email")
    @NotBlank(message = "Work email is required")
    @Size(max = 100, message = "Work email must not exceed 100 characters")
    private String workEmail;

    @Pattern(regexp = "^[+]?[0-9]{10,15}$", message = "Please provide a valid phone number")
    private String workPhone;

    @Pattern(regexp = "^[+]?[0-9]{10,15}$", message = "Please provide a valid mobile number")
    private String personalMobile;

    @Email(message = "Please provide a valid personal email")
    @Size(max = 100, message = "Personal email must not exceed 100 characters")
    private String personalEmail;

    // Address Information
    @NotBlank(message = "Current address is required")
    private String currentAddress;

    private String permanentAddress;

    @Size(max = 100, message = "City must not exceed 100 characters")
    private String city;

    @Size(max = 100, message = "State must not exceed 100 characters")
    private String state;

    @Size(max = 100, message = "Country must not exceed 100 characters")
    private String country;

    @Size(max = 20, message = "Postal code must not exceed 20 characters")
    private String postalCode;

    // Employment Information
    @NotBlank(message = "Department is required")
    @Size(max = 100, message = "Department must not exceed 100 characters")
    private String department;

    @NotBlank(message = "Designation is required")
    @Size(max = 100, message = "Designation must not exceed 100 characters")
    private String designation;

    private EmployeeType employeeType = EmployeeType.FULL_TIME;

    @NotNull(message = "Joining date is required")
    @PastOrPresent(message = "Joining date must be today or in the past")
    private LocalDate joiningDate;

    // Reporting Structure
    private Long managerId;

    // Work Location
    @Size(max = 100, message = "Work location must not exceed 100 characters")
    private String workLocation;

    @Size(max = 50, message = "Floor/Cabin must not exceed 50 characters")
    private String floorCabin;

    // Emergency Contact
    @Size(max = 100, message = "Emergency contact name must not exceed 100 characters")
    private String emergencyContactName;

    @Size(max = 50, message = "Emergency contact relation must not exceed 50 characters")
    private String emergencyContactRelation;

    @Pattern(regexp = "^[+]?[0-9]{10,15}$", message = "Please provide a valid emergency contact number")
    private String emergencyContactPhone;

    // Skills and Qualifications
    private String skills;

    @Size(max = 200, message = "Qualification must not exceed 200 characters")
    private String qualification;

    @Min(value = 0, message = "Years of experience cannot be negative")
    @Max(value = 50, message = "Years of experience cannot exceed 50")
    private Integer yearsOfExperience;

    // Documents
    @Size(max = 20, message = "PAN number must not exceed 20 characters")
    private String panNumber;

    @Size(max = 20, message = "Aadhaar number must not exceed 20 characters")
    private String aadhaarNumber;

    @Size(max = 20, message = "Passport number must not exceed 20 characters")
    private String passportNumber;

    // Bank Details
    @Size(max = 100, message = "Bank name must not exceed 100 characters")
    private String bankName;

    @Size(max = 50, message = "Account number must not exceed 50 characters")
    private String accountNumber;

    @Size(max = 20, message = "IFSC code must not exceed 20 characters")
    private String ifscCode;

    // Profile
    @Size(max = 500, message = "Bio must not exceed 500 characters")
    private String bio;

    // Auto-generated fields
    @NotBlank(message = "Employee code is required")
    @Size(max = 50, message = "Employee code must not exceed 50 characters")
    private String employeeCode;

    // Password for login
    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must be at least 8 characters long")
    private String password;

    // Additional notes during registration
    private String registrationNotes;
}