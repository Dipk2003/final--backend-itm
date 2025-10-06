package com.itech.itech_backend.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Web Controller to handle frontend page routing
 */
@Controller
@RequestMapping("/")
public class WebController {

    /**
     * Serve the registration page
     */
    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

    /**
     * Serve the login page  
     */
    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    /**
     * Serve the OTP verification page
     */
    @GetMapping("/verify-otp")
    public String otpVerificationPage() {
        return "verify-otp";
    }

    /**
     * Serve the home page for authenticated users
     */
    @GetMapping("/home")
    public String homePage() {
        return "home";
    }

    /**
     * Serve the dashboard page
     */
    @GetMapping("/dashboard")
    public String dashboardPage() {
        return "dashboard";
    }

    /**
     * Default root page
     */
    @GetMapping("/")
    public String rootPage() {
        return "index";
    }
}