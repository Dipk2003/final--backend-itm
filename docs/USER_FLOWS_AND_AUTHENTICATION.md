# User Flows and Authentication System - ITM Platform

## Overview
This document details the complete user authentication flows, role-based access control, and approval gating mechanisms in the Indian Trade Mart (ITM) Platform.

## User Roles and Access Control

### 1. **Buyer/User**
- **Registration**: Self-registration with email verification
- **Login Flow**: Direct login → Buyer Dashboard
- **No Approval Required**: Immediate access after email verification
- **Features**: Browse products, place orders, manage cart, support tickets

### 2. **Seller/Vendor**
- **Registration**: Self-registration with business verification
- **Login Flow**: Direct login → Seller Dashboard
- **Plan Enforcement**: Must have active seller plan to list products
- **Features**: Product listing, analytics, lead management, plan management

### 3. **Data Entry Personnel**
- **Registration**: Application-based with detailed form submission
- **Approval Required**: Admin approval with interview process
- **Login Flow**: Login → Approval Check → Data Entry Dashboard
- **Features**: Category management, location data, product content management

### 4. **Employee (Various Positions)**
- **Registration**: Application-based with position-specific requirements
- **Approval Required**: Admin approval with technical assessment
- **Login Flow**: Login → Approval Check → Role-specific Dashboard
- **Features**: Depends on position (Developer, Manager, HR, etc.)

### 5. **Admin/Super Admin/CTO**
- **Registration**: Manual creation by existing admins
- **Login Flow**: Direct login → Admin Dashboard
- **No Approval Required**: Administrative privilege
- **Features**: Platform management, user approvals, analytics

### 6. **Customer Support**
- **Registration**: Admin-assigned role
- **Login Flow**: Direct login → Support Dashboard
- **Features**: Ticket management, live chat, user assistance

---

## Detailed Authentication Flows

### 1. **Buyer Login Flow**
```
User enters credentials → EnhancedAuthenticationService
                      ↓
                 Validate credentials
                      ↓
                 Check user.isActive
                      ↓
              Generate JWT token
                      ↓
           Return success response
                      ↓
       Redirect to /buyer/dashboard
```

**Response Example:**
```json
{
  "success": true,
  "message": "Login successful",
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "user": {
    "id": 123,
    "name": "John Doe",
    "email": "john@example.com",
    "role": "BUYER"
  },
  "dashboardUrl": "/buyer/dashboard",
  "requiresApproval": false
}
```

### 2. **Data Entry Login Flow**
```
User enters credentials → EnhancedAuthenticationService
                      ↓
                 Validate credentials
                      ↓
          checkDataEntryApproval(user)
                      ↓
        Find DataEntryRegistration by userAccount
                      ↓
    Check registration.approvalStatus:
    
    PENDING → Block login, return approval message
    INTERVIEW_SCHEDULED → Block login, show interview details
    ASSESSMENT_PENDING → Block login, show pending message
    REJECTED → Block login, show rejection reason
    APPROVED → Allow login, generate token
                      ↓
     Redirect to /data-entry/dashboard
```

**Blocked Response Example:**
```json
{
  "success": false,
  "message": "Your Data Entry application is under review. Please wait for admin approval.",
  "requiresApproval": true,
  "approvalDetails": {
    "applicationType": "DATA_ENTRY",
    "appliedAt": "2024-01-15T10:30:00",
    "status": "PENDING",
    "daysSinceApplication": 5,
    "message": "Application under review by admin team"
  }
}
```

### 3. **Employee Login Flow**
```
User enters credentials → EnhancedAuthenticationService
                      ↓
                 Validate credentials
                      ↓
          checkEmployeeApproval(user)
                      ↓
    Check both new EmployeeRegistration and old EmployeeProfile
                      ↓
    Check registration/profile status:
    
    PENDING/INACTIVE → Block login
    INTERVIEW_SCHEDULED → Block login, show interview details
    ASSESSMENT_PENDING → Block login, show assessment pending
    REJECTED/TERMINATED → Block login, show rejection
    APPROVED/ACTIVE → Allow login, generate token
                      ↓
     Redirect to role-specific dashboard
```

### 4. **Admin Login Flow**
```
User enters credentials → EnhancedAuthenticationService
                      ↓
                 Validate credentials
                      ↓
      checkApprovalStatus(user) → Always approved for admins
                      ↓
              Generate JWT token
                      ↓
           Return success response
                      ↓
       Redirect to /admin/dashboard
```

---

## Registration and Approval Processes

### Data Entry Registration Process

#### 1. **Application Submission**
```java
POST /api/employee/data-entry/register
```
**Process:**
1. Validate application data
2. Check for duplicate email/phone
3. Create DataEntryRegistration with status = PENDING
4. Send acknowledgment email to applicant
5. Send notification email to all admins

#### 2. **Admin Review Process**
```java
GET /api/admin/registrations/data-entry/pending
POST /api/admin/registrations/data-entry/{id}/schedule-interview
POST /api/admin/registrations/data-entry/{id}/approve
POST /api/admin/registrations/data-entry/{id}/reject
```

#### 3. **Interview Process**
- Schedule interview → Status: INTERVIEW_SCHEDULED
- Conduct interview → Update feedback and scores
- Pass/Fail decision → Status: ASSESSMENT_PENDING or REJECTED

#### 4. **Final Approval**
- Admin approves → Status: APPROVED
- Create User account with DATA_ENTRY role
- Send credentials email
- Enable login access

### Employee Registration Process

#### 1. **Position-Based Application**
```java
POST /api/employee/register
```
**Validation includes:**
- Minimum experience requirements per position
- Salary expectation validation
- Required skills verification
- Technical assessment

#### 2. **Multi-Stage Approval**
1. **Initial Screening**: Admin reviews application
2. **Interview Scheduling**: Technical + behavioral assessment
3. **Score Evaluation**: Technical and behavioral scores
4. **Final Decision**: Approve/reject based on combined assessment

---

## Seller Plan Integration

### 1. **Seller Plan Enforcement**
```java
// In VendorController - before any product operations
@PreAuthorize("@sellerPlanService.hasActivePlan(authentication.name)")
```

### 2. **Plan Check Flow**
```
Seller attempts product operation → Check active plan
                                  ↓
                        hasActivePlan(email)?
                                  ↓
    No → Return plan purchase required response
    Yes → Check plan limits (products, leads, etc.)
                                  ↓
    Within limits → Allow operation
    Exceeded → Return upgrade plan response
```

### 3. **Plan Purchase Flow**
```
Seller selects plan → Payment gateway integration
                   ↓
            Payment successful?
                   ↓
    Yes → Create/Update SellerPlanSubscription
       → Enable plan features
       → Update usage limits
                   ↓
    No → Return payment failed response
```

---

## Dashboard Access Matrix

| Role | Dashboard URL | Required Approval | Special Checks |
|------|---------------|-------------------|----------------|
| BUYER | `/buyer/dashboard` | ❌ | Email verification only |
| VENDOR | `/vendor/dashboard` | ❌ | Active seller plan recommended |
| DATA_ENTRY | `/data-entry/dashboard` | ✅ | DataEntryRegistration.APPROVED |
| EMPLOYEE | `/employee/dashboard` | ✅ | EmployeeRegistration.APPROVED |
| MANAGER | `/manager/dashboard` | ✅ | EmployeeRegistration.APPROVED |
| TEAM_LEAD | `/team-lead/dashboard` | ✅ | EmployeeRegistration.APPROVED |
| HR | `/hr/dashboard` | ✅ | EmployeeRegistration.APPROVED |
| SUPPORT | `/support/dashboard` | ❌ | Admin assignment |
| ADMIN | `/admin/dashboard` | ❌ | Admin privileges |
| SUPER_ADMIN | `/admin/dashboard` | ❌ | Super admin privileges |
| CTO | `/admin/dashboard` | ❌ | CTO privileges |

---

## API Endpoint Security

### Authentication Endpoints
```
POST /api/auth/login → EnhancedAuthenticationService.authenticateWithApprovalCheck()
POST /api/auth/register/buyer → Standard registration
POST /api/auth/register/seller → Standard registration
POST /api/employee/data-entry/register → DataEntryRegistrationService.createRegistration()
POST /api/employee/register → EmployeeRegistrationService.createRegistration()
```

### Protected Endpoints
```
/api/buyer/** → Requires BUYER role + active account
/api/vendor/** → Requires VENDOR role + recommended active plan
/api/data-entry/** → Requires DATA_ENTRY role + approved registration
/api/employee/** → Requires EMPLOYEE role + approved registration
/api/admin/** → Requires ADMIN/SUPER_ADMIN/CTO role
/api/support/** → Requires SUPPORT role
```

---

## Database Schema Relationships

### User Account Linking
```sql
-- Core user table
users (id, email, role, is_active, is_verified, ...)

-- Registration tables
data_entry_registrations (id, email, approval_status, user_account_id, ...)
employee_registrations (id, email, position, approval_status, user_account_id, ...)
employee_profiles (id, user_id, status, department, ...)

-- Business tables
seller_plan_subscriptions (id, vendor_id, plan_id, is_active, ...)
```

### Approval Status Flow
```
PENDING → INTERVIEW_SCHEDULED → ASSESSMENT_PENDING → APPROVED/REJECTED
   ↓              ↓                    ↓                 ↓
Block login   Block login        Block login      Allow login
```

---

## Error Handling and Messages

### Common Error Responses

#### Invalid Credentials
```json
{
  "success": false,
  "message": "Invalid email or password",
  "errorCode": "INVALID_CREDENTIALS"
}
```

#### Pending Approval
```json
{
  "success": false,
  "message": "Your application is under review. Please wait for admin approval.",
  "requiresApproval": true,
  "approvalDetails": {
    "applicationType": "DATA_ENTRY",
    "status": "PENDING",
    "daysSinceApplication": 3
  }
}
```

#### Interview Required
```json
{
  "success": false,
  "message": "Interview scheduled for 2024-01-20T14:00:00. Please complete your interview first.",
  "requiresApproval": true,
  "approvalDetails": {
    "applicationType": "EMPLOYEE",
    "status": "INTERVIEW_SCHEDULED",
    "interviewDateTime": "2024-01-20T14:00:00"
  }
}
```

#### Rejected Application
```json
{
  "success": false,
  "message": "Application rejected. Reason: Insufficient experience for the position",
  "requiresApproval": true,
  "approvalDetails": {
    "applicationType": "EMPLOYEE",
    "status": "REJECTED",
    "rejectionReason": "Insufficient experience for the position"
  }
}
```

---

## Frontend Integration

### Login Component Handling
```javascript
// Login response handling
const handleLoginResponse = (response) => {
  if (response.success) {
    // Store JWT token
    localStorage.setItem('authToken', response.token);
    localStorage.setItem('userRole', response.user.role);
    
    // Redirect to dashboard
    window.location.href = response.dashboardUrl;
  } else if (response.requiresApproval) {
    // Show approval status modal
    showApprovalStatusModal(response.approvalDetails);
  } else {
    // Show error message
    showError(response.message);
  }
};
```

### Role-Based Route Protection
```javascript
const ProtectedRoute = ({ children, requiredRole, requiredApproval }) => {
  const userRole = localStorage.getItem('userRole');
  const token = localStorage.getItem('authToken');
  
  if (!token) {
    return <Navigate to="/login" />;
  }
  
  if (requiredRole && userRole !== requiredRole) {
    return <Navigate to="/unauthorized" />;
  }
  
  if (requiredApproval) {
    // Additional approval check via API
    return <ApprovalGateWrapper>{children}</ApprovalGateWrapper>;
  }
  
  return children;
};
```

---

## Monitoring and Analytics

### Login Attempt Tracking
```java
// Track login attempts, failures, approval blocks
@EventListener
public void handleLoginAttempt(LoginAttemptEvent event) {
    // Log to analytics system
    // Track failure reasons
    // Monitor approval backlogs
}
```

### Admin Dashboard Metrics
- Pending approvals count by type
- Average approval processing time
- Interview completion rates
- Rejection reasons analysis
- Monthly registration trends

---

This comprehensive flow ensures secure, role-based access while maintaining a smooth user experience for approved users and clear guidance for those requiring approval.