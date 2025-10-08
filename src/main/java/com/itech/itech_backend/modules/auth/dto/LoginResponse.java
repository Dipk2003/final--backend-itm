package com.itech.itech_backend.modules.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {
    
    /**
     * Whether login was successful
     */
    private boolean success;
    
    /**
     * Response message
     */
    private String message;
    
    /**
     * JWT token (only if successful)
     */
    private String token;
    
    /**
     * User details (only if successful)
     */
    private Map<String, Object> user;
    
    /**
     * Dashboard URL to redirect to (only if successful)
     */
    private String dashboardUrl;
    
    /**
     * Whether login failed due to pending approval
     */
    private boolean requiresApproval;
    
    /**
     * Approval details if approval is required
     */
    private Map<String, Object> approvalDetails;
    
    /**
     * Token expiry time in milliseconds (only if successful)
     */
    private Long tokenExpiry;
    
    /**
     * User permissions/roles (only if successful)
     */
    private Map<String, Object> permissions;
    
    /**
     * Error code (only if unsuccessful)
     */
    private String errorCode;
    
    /**
     * Additional error details (only if unsuccessful)
     */
    private Map<String, Object> errorDetails;
}