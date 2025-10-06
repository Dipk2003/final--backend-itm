package com.itech.itech_backend.controller;

import com.itech.itech_backend.modules.shared.service.EmailService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/test")
@Slf4j
public class EmailTestController {

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Autowired
    private EmailService emailService;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${email.simulation.enabled:true}")
    private boolean simulationEnabled;

    @PostMapping("/email")
    public Map<String, Object> testEmail(@RequestBody Map<String, String> request) {
        Map<String, Object> response = new HashMap<>();
        String email = request.get("email");
        String testOtp = "123456";

        try {
            log.info("🧪 EMAIL TEST - Testing email delivery to: {}", email);
            
            // Configuration check
            response.put("mailSenderConfigured", mailSender != null);
            response.put("mailUsername", mailUsername);
            response.put("simulationEnabled", simulationEnabled);
            response.put("targetEmail", email);

            if (mailSender == null) {
                response.put("status", "error");
                response.put("message", "JavaMailSender not configured");
                return response;
            }

            if (simulationEnabled) {
                response.put("status", "warning");
                response.put("message", "Simulation mode is enabled - email will be logged to console");
            }

            // Test connection and send email
            log.info("🧪 Attempting to send test OTP email...");
            emailService.sendOtp(email, testOtp);
            
            response.put("status", "success");
            response.put("message", "Test email sent successfully");
            response.put("testOtp", testOtp);
            response.put("note", "Check your email inbox (and spam folder)");
            
            log.info("✅ Test email completed for: {}", email);
            
        } catch (Exception e) {
            log.error("❌ Test email failed for {}: {}", email, e.getMessage(), e);
            response.put("status", "error");
            response.put("message", "Failed to send test email: " + e.getMessage());
            response.put("errorType", e.getClass().getSimpleName());
        }

        return response;
    }

    @GetMapping("/email/status")
    public Map<String, Object> getEmailStatus() {
        Map<String, Object> status = new HashMap<>();
        
        status.put("mailSenderConfigured", mailSender != null);
        status.put("mailUsername", mailUsername);
        status.put("simulationEnabled", simulationEnabled);
        
        if (mailSender != null) {
            try {
                // Test connection by creating a message
                mailSender.createMimeMessage();
                status.put("connectionStatus", "available");
            } catch (Exception e) {
                status.put("connectionStatus", "error");
                status.put("connectionError", e.getMessage());
            }
        } else {
            status.put("connectionStatus", "not_configured");
        }
        
        return status;
    }
}