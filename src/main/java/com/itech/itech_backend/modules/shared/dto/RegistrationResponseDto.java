package com.itech.itech_backend.modules.shared.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegistrationResponseDto {
    
    public enum Status {
        SUCCESS,
        EMAIL_ALREADY_REGISTERED,
        USER_EXISTS_NOT_VERIFIED,
        ERROR
    }
    
    private Status status;
    private String message;
    private String email;
    private boolean isVerified;
    private boolean shouldLogin;
    private boolean shouldVerifyOtp;
    
    public static RegistrationResponseDto emailAlreadyRegistered(String email) {
        return RegistrationResponseDto.builder()
                .status(Status.EMAIL_ALREADY_REGISTERED)
                .message("This email is already registered and verified. Please login instead.")
                .email(email)
                .isVerified(true)
                .shouldLogin(true)
                .shouldVerifyOtp(false)
                .build();
    }
    
    public static RegistrationResponseDto userExistsNotVerified(String email) {
        return RegistrationResponseDto.builder()
                .status(Status.USER_EXISTS_NOT_VERIFIED)
                .message("Account found but not verified. OTP has been sent to your email.")
                .email(email)
                .isVerified(false)
                .shouldLogin(false)
                .shouldVerifyOtp(true)
                .build();
    }
    
    public static RegistrationResponseDto success(String email, String message) {
        return RegistrationResponseDto.builder()
                .status(Status.SUCCESS)
                .message(message)
                .email(email)
                .isVerified(false)
                .shouldLogin(false)
                .shouldVerifyOtp(true)
                .build();
    }
    
    public static RegistrationResponseDto error(String message) {
        return RegistrationResponseDto.builder()
                .status(Status.ERROR)
                .message(message)
                .shouldLogin(false)
                .shouldVerifyOtp(false)
                .build();
    }
}