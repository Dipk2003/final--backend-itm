# 🚀 ADMIN & EMPLOYEE REGISTRATION GUIDE
**Indian Trade Mart Platform**

## 📋 **PROBLEM SOLVED**
✅ **Admin Registration** - Multiple admin accounts creation  
✅ **Employee Registration** - With approval workflow  
✅ **Employee Approval System** - Admin can approve/reject employee registrations  
✅ **Initial Bootstrap** - System setup for first-time deployment  

---

## 🔧 **SOLUTION OVERVIEW**

### **1. ADMIN REGISTRATION & MANAGEMENT**

#### **Bootstrap Initial Admin Setup**
```bash
# Check if setup is required
GET /admin/bootstrap/setup-required

# Response:
{
  "setupRequired": true/false,
  "message": "No admins found. Initial setup required."
}
```

#### **Create Initial Admin (First Admin)**
```bash
POST /admin/bootstrap/create-initial-admin

# Request Body:
{
  "name": "Main Administrator",
  "email": "admin@indiantrademart.com", 
  "phone": "9999999901",
  "password": "Admin@123",
  "department": "Administration",
  "designation": "System Administrator"
}

# Response:
{
  "success": true,
  "message": "INITIAL ADMIN created successfully",
  "adminId": 1,
  "adminName": "Main Administrator", 
  "adminEmail": "admin@indiantrademart.com",
  "type": "INITIAL_ADMIN"
}
```

#### **Create 5 Default Admins (Bulk Creation)**
```bash
POST /admin/bootstrap/create-default-admins

# Response:
{
  "success": true,
  "message": "Created 5 default admins",
  "createdAdmins": [...],
  "totalCreated": 5,
  "totalSkipped": 0,
  "skippedEmails": []
}

# Default Admins Created:
# 1. admin@indiantrademart.com (Main Admin)
# 2. operations@indiantrademart.com (Operations Admin)
# 3. support@indiantrademart.com (Support Admin)
# 4. tech@indiantrademart.com (Tech Admin)
# 5. business@indiantrademart.com (Business Admin)
# All with password: Admin@123
```

#### **Create Additional Admin**
```bash
POST /admin/bootstrap/create-admin

# Request Body:
{
  "name": "New Admin",
  "email": "newadmin@indiantrademart.com",
  "phone": "9999999906", 
  "password": "NewAdmin@123"
}
```

#### **Admin Management**
```bash
# Get all admins
GET /admin/bootstrap/admin-list

# Deactivate admin
POST /admin/bootstrap/deactivate-admin/{adminId}

# Activate admin  
POST /admin/bootstrap/activate-admin/{adminId}
```

---

### **2. EMPLOYEE REGISTRATION & APPROVAL SYSTEM**

#### **Employee Self Registration**
```bash
POST /employee/register

# Request Body:
{
  "firstName": "John",
  "lastName": "Doe", 
  "middleName": "Smith",
  "workEmail": "john.doe@indiantrademart.com",
  "workPhone": "9876543210",
  "personalMobile": "9876543211",
  "personalEmail": "john.personal@gmail.com",
  "currentAddress": "123 Main Street, Mumbai",
  "city": "Mumbai",
  "state": "Maharashtra", 
  "country": "India",
  "postalCode": "400001",
  "department": "Data Entry",
  "designation": "Data Entry Operator",
  "employeeType": "FULL_TIME",
  "joiningDate": "2025-01-01",
  "workLocation": "Mumbai Office",
  "emergencyContactName": "Jane Doe",
  "emergencyContactRelation": "Wife",
  "emergencyContactPhone": "9876543212",
  "qualification": "Bachelor's Degree",
  "yearsOfExperience": 2,
  "employeeCode": "EMP001",
  "password": "Employee@123",
  "registrationNotes": "Applying for data entry position"
}

# Response:
{
  "success": true,
  "message": "Registration successful! Your application is pending admin approval.",
  "employeeId": 1,
  "employeeCode": "EMP001",
  "status": "PENDING_APPROVAL"
}
```

#### **Admin Employee Management**

##### **Get Pending Approvals**
```bash
GET /employee/pending-approvals
# (Admin only - requires ADMIN role)

# Response:
[
  {
    "id": 1,
    "employeeCode": "EMP001",
    "firstName": "John",
    "lastName": "Doe", 
    "workEmail": "john.doe@indiantrademart.com",
    "department": "Data Entry",
    "designation": "Data Entry Operator",
    "status": "INACTIVE",
    "joiningDate": "2025-01-01"
  }
]
```

##### **Approve Employee**
```bash
POST /employee/approve/{employeeId}
# (Admin only)

# Response:
{
  "success": true,
  "message": "Employee approved successfully",
  "employeeId": 1,
  "employeeName": "John Doe"
}
```

##### **Reject Employee**
```bash
POST /employee/reject/{employeeId}

# Request Body:
{
  "reason": "Incomplete documents. Please provide PAN card and address proof."
}

# Response:
{
  "success": true,
  "message": "Employee registration rejected",
  "employeeId": 1,
  "reason": "Incomplete documents..."
}
```

#### **Employee Status Check**
```bash
GET /employee/registration-status/{email}

# Response:
{
  "registered": true,
  "employeeId": 1,
  "employeeCode": "EMP001",
  "name": "John Doe",
  "status": "ACTIVE",
  "department": "Data Entry",
  "message": "Registration approved - you can now login",
  "canLogin": true
}
```

---

### **3. LOGIN FLOWS AFTER APPROVAL**

#### **Employee Login**
```bash
POST /auth/data-entry/login

# Request Body:
{
  "emailOrPhone": "john.doe@indiantrademart.com",
  "password": "Employee@123"
}

# Response (if approved):
{
  "success": true,
  "token": "jwt-token-here",
  "user": {
    "id": 1,
    "name": "John Doe",
    "email": "john.doe@indiantrademart.com",
    "role": "DATA_ENTRY"
  }
}
```

#### **Admin Login**
```bash
POST /auth/admin/login

# Request Body:
{
  "emailOrPhone": "admin@indiantrademart.com",
  "password": "Admin@123"  
}
```

---

## 🔄 **COMPLETE WORKFLOW**

### **STEP 1: Initial System Setup**
1. **Check Setup Required**: `GET /admin/bootstrap/setup-required`
2. **Create 5 Default Admins**: `POST /admin/bootstrap/create-default-admins`
3. **System Ready!** ✅

### **STEP 2: Employee Registration Process**
1. **Employee Registers**: `POST /employee/register`
2. **System Status**: `INACTIVE` (Cannot login)
3. **Email Sent to All Admins** 📧
4. **Employee Waits for Approval** ⏳

### **STEP 3: Admin Approval Process**  
1. **Admin Logs In**: `POST /auth/admin/login`
2. **Check Pending Approvals**: `GET /employee/pending-approvals`
3. **Approve Employee**: `POST /employee/approve/{employeeId}`
4. **Employee Status**: `ACTIVE` (Can login) ✅
5. **Approval Email Sent to Employee** 📧

### **STEP 4: Employee Can Now Work**
1. **Employee Logs In**: `POST /auth/data-entry/login`  
2. **Access Employee Dashboard** 🎯
3. **Perform Data Entry Tasks**:
   - Add Cities & Pincodes
   - Create Category Hierarchies
   - Manage Location Data

---

## 📧 **EMAIL NOTIFICATIONS**

### **Admin Notification (On Employee Registration)**
```
Subject: New Employee Registration - Approval Required

Employee Details:
Name: John Doe
Employee Code: EMP001
Email: john.doe@indiantrademart.com
Department: Data Entry
Designation: Data Entry Operator

Please login to admin portal to approve/reject.
Employee ID: 1
```

### **Employee Approval Email**
```
Subject: Employee Registration Approved - Welcome!

Dear John Doe,

Your employee registration has been approved.
Employee Code: EMP001
Department: Data Entry

You can now login using your work email and password.
Welcome to the team!
```

### **Employee Rejection Email**
```
Subject: Employee Registration - Update Required

Dear John Doe,

We need additional information:
- Incomplete documents. Please provide PAN card.

Please contact HR team for assistance.
```

---

## 🎯 **CURRENT STATUS UPDATE**

### ✅ **IMPLEMENTED FEATURES**
- ✅ **Admin Registration System** (Multiple admins)
- ✅ **Employee Registration with Approval**
- ✅ **Email Notification System**
- ✅ **Bootstrap/Initial Setup**
- ✅ **Role-based Access Control**
- ✅ **Status Management (ACTIVE/INACTIVE)**

### 🔄 **WORKFLOW STATUS**
- ✅ **Admin can register** → Multiple admins supported
- ✅ **Employee registers** → Status: INACTIVE (Cannot login)  
- ✅ **Admin gets notified** → Email sent to all admins
- ✅ **Admin approves** → Employee Status: ACTIVE (Can login)
- ✅ **Employee can work** → Dashboard access granted

---

## 🚀 **QUICK START COMMANDS**

```bash
# 1. Create Default Admins (First Time Only)
curl -X POST http://localhost:8080/admin/bootstrap/create-default-admins

# 2. Employee Registration
curl -X POST http://localhost:8080/employee/register \
-H "Content-Type: application/json" \
-d '{
  "firstName": "John",
  "lastName": "Doe",
  "workEmail": "john@indiantrademart.com",
  "workPhone": "9876543210",
  "department": "Data Entry",
  "designation": "Data Entry Operator",
  "employeeCode": "EMP001",
  "password": "Employee@123"
}'

# 3. Admin Login
curl -X POST http://localhost:8080/auth/admin/login \
-H "Content-Type: application/json" \
-d '{
  "emailOrPhone": "admin@indiantrademart.com",
  "password": "Admin@123"
}'

# 4. Check Pending Approvals
curl -X GET http://localhost:8080/employee/pending-approvals \
-H "Authorization: Bearer YOUR-ADMIN-JWT-TOKEN"

# 5. Approve Employee
curl -X POST http://localhost:8080/employee/approve/1 \
-H "Authorization: Bearer YOUR-ADMIN-JWT-TOKEN"
```

---

## 🎊 **SUMMARY**

**Problem**: ✅ **SOLVED**
- Admin registration ✅
- Employee registration with approval ✅  
- Proper workflow management ✅
- Email notifications ✅
- Role-based access ✅

**Your Indian Trade Mart Platform is now ready with:**
- 5 Default Admin Accounts
- Employee Registration & Approval System
- Proper Access Controls
- Email Notification System
- Complete Workflow Management

**Next Step**: Build the frontend React components to use these APIs! 🚀