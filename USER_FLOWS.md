# 🔄 User Flows & Data Mapping - Indian Trade Mart Platform

## 📋 Table of Contents
1. [Seller/Vendor Journey](#1-sellervendor-journey)
2. [Buyer Journey](#2-buyer-journey)
3. [Employee Journey](#3-employee-journey)
4. [Admin Journey](#4-admin-journey)
5. [Support Journey](#5-support-journey)
6. [Data Flow Architecture](#6-data-flow-architecture)

---

## 1. Seller/Vendor Journey

### 🔐 **Registration & Authentication Flow**
```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│   Registration  │ ──▶│ Email Verify    │ ──▶│   Login Access  │
│   Form Submit   │    │ (JWT Token)     │    │   Granted       │
└─────────────────┘    └─────────────────┘    └─────────────────┘
         │                       │                       │
         ▼                       ▼                       ▼
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│  User Table     │    │ Email Service   │    │ Role: VENDOR    │
│  Insert Record  │    │ Send Verify     │    │ isActive: true  │
└─────────────────┘    └─────────────────┘    └─────────────────┘
```

**Data Flow:**
```sql
-- Step 1: User Registration
INSERT INTO users (name, email, phone, password, role, is_verified, is_active)
VALUES ('Seller Name', 'seller@email.com', '9876543210', 'hashed_password', 'VENDOR', false, true);

-- Step 2: Email Verification
UPDATE users SET is_verified = true WHERE email = 'seller@email.com';

-- Step 3: Login Authentication
SELECT * FROM users WHERE email = 'seller@email.com' AND is_active = true;
```

### 🏪 **Dashboard Access & Plan Selection**
```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│  Vendor Login   │ ──▶│ Dashboard Load  │ ──▶│  Check Active   │
│  (JWT Validated)│    │ Role: VENDOR    │    │   Plan Status   │
└─────────────────┘    └─────────────────┘    └─────────────────┘
         │                       │                       │
         ▼                       ▼                       ▼
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│  Load Profile   │    │ Vendor Stats    │    │ Plan Required   │
│  & Settings     │    │ Analytics       │    │ For Products    │
└─────────────────┘    └─────────────────┘    └─────────────────┘
```

**API Endpoints:**
```java
// Dashboard Data Loading
GET /api/vendor/dashboard/stats
GET /api/vendor/profile
GET /api/vendor/plans/current

// Plan Check for Operations
@PreAuthorize("@sellerPlanService.hasActivePlan(authentication.name)")
```

### 💳 **Plan Purchase Flow**
```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│  Browse Plans   │ ──▶│ Select Plan &   │ ──▶│  Payment        │ ──▶│  Plan           │
│  (Pricing Page) │    │ Billing Cycle   │    │  Gateway        │    │  Activation     │
└─────────────────┘    └─────────────────┘    └─────────────────┘    └─────────────────┘
         │                       │                       │                       │
         ▼                       ▼                       ▼                       ▼
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│ seller_plans    │    │   Order         │    │   Razorpay      │    │seller_plan_     │
│ Table Query     │    │   Creation      │    │   Integration   │    │subscriptions    │
└─────────────────┘    └─────────────────┘    └─────────────────┘    └─────────────────┘
```

**Data Flow:**
```sql
-- Step 1: Get Available Plans
SELECT * FROM seller_plans WHERE is_active = true ORDER BY price ASC;

-- Step 2: Create Order
INSERT INTO orders (user_id, plan_id, amount, status, payment_gateway)
VALUES (user_id, plan_id, amount, 'PENDING', 'RAZORPAY');

-- Step 3: Payment Success - Activate Plan
INSERT INTO seller_plan_subscriptions 
(user_id, plan_id, start_date, end_date, is_active, payment_status)
VALUES (user_id, plan_id, NOW(), DATE_ADD(NOW(), INTERVAL duration), true, 'PAID');
```

### 📦 **Product Listing Flow**
```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│  Product Form   │ ──▶│  Category &     │ ──▶│  Upload Images  │ ──▶│  Publish        │
│  Basic Details  │    │  Location       │    │  & Videos       │    │  Product        │
└─────────────────┘    └─────────────────┘    └─────────────────┘    └─────────────────┘
         │                       │                       │                       │
         ▼                       ▼                       ▼                       ▼
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│   Validation    │    │  Categories     │    │  File Upload    │    │   products      │
│   & Preview     │    │  API Call       │    │  to S3          │    │  Table Insert   │
└─────────────────┘    └─────────────────┘    └─────────────────┘    └─────────────────┘
```

**Component Flow:**
```typescript
// Frontend: ProductListingFlow.tsx
const steps = [
  'Basic Details',      // Product name, description, price
  'Category Selection', // Category hierarchy selection
  'Location Details',   // State, city, pincode
  'Image Upload',       // Product images and videos
  'Review & Publish'    // Final review and submit
];

// Backend: Product Creation API
POST /api/vendor/products
{
  "name": "Product Name",
  "description": "Product Description",
  "price": 1000,
  "categoryId": 123,
  "subCategoryId": 456,
  "microCategoryId": 789,
  "stateId": 1,
  "cityId": 100,
  "pincode": "400001",
  "images": ["image1.jpg", "image2.jpg"]
}
```

---

## 2. Buyer Journey

### 🛍️ **Registration & Product Browsing**
```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│  Buyer Register │ ──▶│  Email Verify   │ ──▶│  Buyer          │ ──▶│  Browse         │
│  (Quick Sign)   │    │  & Login        │    │  Dashboard      │    │  Products       │
└─────────────────┘    └─────────────────┘    └─────────────────┘    └─────────────────┘
         │                       │                       │                       │
         ▼                       ▼                       ▼                       ▼
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│ User: BUYER     │    │  Role Access    │    │  Dashboard      │    │  Product        │
│ No Approval     │    │  Immediate      │    │  Components     │    │  Search & Filter│
└─────────────────┘    └─────────────────┘    └─────────────────┘    └─────────────────┘
```

### 🛒 **Shopping & Order Flow**
```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│  Product        │ ──▶│  Add to Cart/   │ ──▶│  Contact        │ ──▶│  Place Order/   │
│  Discovery      │    │  Wishlist       │    │  Seller         │    │  Get Quote      │
└─────────────────┘    └─────────────────┘    └─────────────────┘    └─────────────────┘
         │                       │                       │                       │
         ▼                       ▼                       ▼                       ▼
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│  Search API     │    │  cart_items     │    │  Create Inquiry │    │  orders         │
│  Filter/Sort    │    │  wishlist       │    │  or Lead        │    │  Table          │
└─────────────────┘    └─────────────────┘    └─────────────────┘    └─────────────────┘
```

**Data Operations:**
```sql
-- Product Search
SELECT p.*, c.name as category_name, u.name as vendor_name
FROM products p
JOIN categories c ON p.category_id = c.id
JOIN users u ON p.vendor_id = u.id
WHERE p.name LIKE '%search_term%' 
AND p.is_active = true
ORDER BY p.created_at DESC;

-- Add to Cart
INSERT INTO cart_items (user_id, product_id, quantity, price)
VALUES (buyer_id, product_id, 1, product_price);

-- Create Order/Inquiry
INSERT INTO inquiries (buyer_id, vendor_id, product_id, message, status)
VALUES (buyer_id, vendor_id, product_id, 'Interested in bulk purchase', 'PENDING');
```

---

## 3. Employee Journey

### 👥 **Application & Approval Process**
```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│  Employee       │ ──▶│  Admin Review   │ ──▶│  Interview      │ ──▶│  Final          │
│  Application    │    │  & Screening    │    │  Process        │    │  Approval       │
└─────────────────┘    └─────────────────┘    └─────────────────┘    └─────────────────┘
         │                       │                       │                       │
         ▼                       ▼                       ▼                       ▼
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│employee_        │    │   Status:       │    │  Schedule       │    │  Create User    │
│registrations    │    │   PENDING       │    │  Interview      │    │  Account        │
└─────────────────┘    └─────────────────┘    └─────────────────┘    └─────────────────┘
```

### 📝 **Data Entry Tasks**
```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│  Employee       │ ──▶│  Category       │ ──▶│  Location       │ ──▶│  Content        │
│  Login          │    │  Management     │    │  Management     │    │  Management     │
└─────────────────┘    └─────────────────┘    └─────────────────┘    └─────────────────┘
         │                       │                       │                       │
         ▼                       ▼                       ▼                       ▼
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│  Role: DATA_    │    │  categories,    │    │  states, cities │    │  Meta Data      │
│  ENTRY          │    │  sub_categories │    │  pincodes       │    │  Management     │
└─────────────────┘    └─────────────────┘    └─────────────────┘    └─────────────────┘
```

**Employee APIs:**
```java
// Category Management
POST /api/employee/categories
PUT /api/employee/categories/{id}
DELETE /api/employee/categories/{id}

// Location Management  
POST /api/employee/locations/states
POST /api/employee/locations/cities
POST /api/employee/locations/pincodes
```

---

## 4. Admin Journey

### 🔧 **System Management Flow**
```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│  Admin Login    │ ──▶│  Admin          │ ──▶│  User           │ ──▶│  Platform       │
│  (No Approval)  │    │  Dashboard      │    │  Management     │    │  Configuration  │
└─────────────────┘    └─────────────────┘    └─────────────────┘    └─────────────────┘
         │                       │                       │                       │
         ▼                       ▼                       ▼                       ▼
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│  Role: ADMIN    │    │  Analytics &    │    │  Approve/Reject │    │  System         │
│  Full Access    │    │  Reports        │    │  Applications   │    │  Settings       │
└─────────────────┘    └─────────────────┘    └─────────────────┘    └─────────────────┘
```

### 📊 **Employee Approval Workflow**
```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│  View Pending   │ ──▶│  Review         │ ──▶│  Schedule       │ ──▶│  Approve/       │
│  Applications   │    │  Application    │    │  Interview      │    │  Reject         │
└─────────────────┘    └─────────────────┘    └─────────────────┘    └─────────────────┘
         │                       │                       │                       │
         ▼                       ▼                       ▼                       ▼
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│GET /api/admin/  │    │  Detailed       │    │  Update Status  │    │  Create User    │
│registrations    │    │  Review Form    │    │  to INTERVIEW   │    │  if Approved    │
└─────────────────┘    └─────────────────┘    └─────────────────┘    └─────────────────┘
```

---

## 5. Support Journey

### 🎧 **Customer Support Flow**
```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│  Support Login  │ ──▶│  Support        │ ──▶│  Handle         │ ──▶│  Chat &         │
│  (Assigned)     │    │  Dashboard      │    │  Tickets        │    │  Live Support   │
└─────────────────┘    └─────────────────┘    └─────────────────┘    └─────────────────┘
         │                       │                       │                       │
         ▼                       ▼                       ▼                       ▼
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│  Role: SUPPORT  │    │  Ticket Queue   │    │support_tickets  │    │  chat_messages  │
│  No Approval    │    │  & Analytics    │    │  Management     │    │  Real-time      │
└─────────────────┘    └─────────────────┘    └─────────────────┘    └─────────────────┘
```

---

## 6. Data Flow Architecture

### 🏗️ **System Architecture**
```
┌─────────────────────────────────────────────────────────────────────────────┐
│                             Frontend (Next.js)                              │
├─────────────────────────────────────────────────────────────────────────────┤
│  📱 Dashboard Routes         🔐 Auth Components       🛒 Feature Modules    │
│  /dashboard/vendor-panel     LoginForm                VendorDashboard       │
│  /dashboard/buyer            RegisterForm             ProductListing        │
│  /dashboard/admin            RoleGuard               PlanPurchase          │
│  /dashboard/employee         ApprovalGate            ChatSystem            │
│  /dashboard/support          ProtectedRoute          Analytics             │
└─────────────────────────────────────────────────────────────────────────────┘
                                        │
                                        ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                          API Gateway (Spring Boot)                          │
├─────────────────────────────────────────────────────────────────────────────┤
│  🔒 Security Layer           📋 Controller Layer      🔧 Service Layer      │
│  JWT Authentication         AuthController            UserService            │
│  Role-based Access          VendorController          ProductService         │
│  Method Security            BuyerController           PaymentService         │
│  CORS Configuration         AdminController           AnalyticsService       │
│  Rate Limiting              EmployeeController        NotificationService    │
└─────────────────────────────────────────────────────────────────────────────┘
                                        │
                                        ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                           Data Layer (PostgreSQL)                           │
├─────────────────────────────────────────────────────────────────────────────┤
│  👤 User Management         📦 Business Logic        📊 Analytics          │
│  users                      products                  analytics_data        │
│  employee_registrations     categories                user_sessions         │
│  seller_plan_subscriptions  orders                   performance_metrics   │
│  support_tickets            inquiries                 audit_logs            │
│  chat_messages              leads                     system_logs           │
└─────────────────────────────────────────────────────────────────────────────┘
```

### 🔄 **Real-time Data Flow**
```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│  User Action    │ ──▶│  Frontend       │ ──▶│  API Endpoint   │ ──▶│  Database       │
│  (Button Click) │    │  Event Handler  │    │  Processing     │    │  Transaction    │
└─────────────────┘    └─────────────────┘    └─────────────────┘    └─────────────────┘
         │                       │                       │                       │
         ▼                       ▼                       ▼                       ▼
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│  UI Update      │ ◀──│  Response       │ ◀──│  JSON Response  │ ◀──│  Data Return    │
│  State Change   │    │  Handling       │    │  Formation      │    │  with Joins     │
└─────────────────┘    └─────────────────┘    └─────────────────┘    └─────────────────┘
```

### 📊 **Analytics Data Pipeline**
```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│  User           │ ──▶│  Event          │ ──▶│  Analytics      │ ──▶│  Dashboard      │
│  Interactions   │    │  Tracking       │    │  Processing     │    │  Visualization  │
└─────────────────┘    └─────────────────┘    └─────────────────┘    └─────────────────┘
         │                       │                       │                       │
         ▼                       ▼                       ▼                       ▼
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│  Page Views     │    │  Event Logger   │    │  Data           │    │  Charts &       │
│  Button Clicks  │    │  Session Track  │    │  Aggregation    │    │  Reports        │
│  Form Submits   │    │  Performance    │    │  Metrics        │    │  KPI Display    │
└─────────────────┘    └─────────────────┘    └─────────────────┘    └─────────────────┘
```

---

## 🎯 **Key Integration Points**

### **Authentication Flow:**
1. Frontend login → JWT generation → Role validation → Dashboard routing
2. Every API call includes JWT token validation
3. Role-based method access control (@PreAuthorize)

### **Product Listing Flow:**
1. Category selection → Location selection → Image upload → Database storage
2. Search indexing → Elastic search integration (future)
3. Real-time inventory updates

### **Payment Flow:**
1. Plan selection → Razorpay integration → Webhook handling → Plan activation
2. Order processing → Payment confirmation → Notification system

### **Support System:**
1. Ticket creation → Assignment → Real-time chat → Resolution tracking
2. Knowledge base integration → Automated responses

This comprehensive flow documentation shows how your Indian Trade Mart platform handles all user journeys with complete data mapping from frontend interactions to database operations. All major flows are implemented and working! 🚀