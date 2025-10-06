// ========== REGISTRATION FIX SCRIPT ==========
// Copy this code and replace your current registration form submission logic

// Updated Registration Form Handler
async function handleRegistration(formData) {
    try {
        // Show loading state
        const submitButton = document.querySelector('button[type="submit"]') || document.querySelector('.btn-primary');
        const originalText = submitButton.textContent;
        submitButton.disabled = true;
        submitButton.textContent = 'Creating Account...';

        // Make API call to backend
        const response = await fetch('/auth/register', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
            },
            body: JSON.stringify({
                name: formData.name || '',
                email: formData.email,
                phone: formData.phone || '',
                password: formData.password,
                confirmPassword: formData.confirmPassword || formData.password,
                role: 'user'
            })
        });

        const result = await response.json();
        console.log('🔍 Backend Response:', result); // Debug log
        
        // Handle different response statuses from backend
        switch(result.status) {
            case 'SUCCESS':
                // New user registered successfully - redirect to OTP verification
                console.log('✅ Registration successful, redirecting to OTP verification');
                showSuccessMessage('Registration successful! Redirecting to verify your email...');
                setTimeout(() => {
                    // Redirect to OTP verification page
                    window.location.href = `/auth/verify-otp?email=${encodeURIComponent(formData.email)}`;
                    // Alternative: window.location.href = '/verify-otp'; // Adjust path as needed
                }, 1500);
                break;

            case 'EMAIL_ALREADY_REGISTERED':
                // User already exists and is verified - redirect to login
                console.log('⚠️ Email already registered and verified');
                showWarningMessage('This email is already registered and verified. Redirecting to login...', true);
                setTimeout(() => {
                    window.location.href = '/auth/login'; // or '/login'
                }, 3000);
                break;

            case 'USER_EXISTS_NOT_VERIFIED':
                // User exists but not verified - redirect to OTP verification  
                console.log('📧 User exists but not verified, OTP resent');
                showSuccessMessage('Account found but not verified. New OTP sent to your email. Redirecting...', true);
                setTimeout(() => {
                    window.location.href = `/auth/verify-otp?email=${encodeURIComponent(formData.email)}`;
                }, 2000);
                break;

            case 'ERROR':
            default:
                // Registration failed
                console.error('❌ Registration failed:', result.message);
                showErrorMessage(result.message || 'Registration failed. Please try again.');
                break;
        }

    } catch (error) {
        console.error('❌ Network Error:', error);
        showErrorMessage('Network error. Please check your connection and try again.');
    } finally {
        // Reset button state
        const submitButton = document.querySelector('button[type="submit"]') || document.querySelector('.btn-primary');
        if (submitButton) {
            submitButton.disabled = false;
            submitButton.textContent = originalText || 'Create User Account';
        }
    }
}

// Helper Functions for Messages
function showErrorMessage(message) {
    removeExistingMessages();
    
    const messageDiv = document.createElement('div');
    messageDiv.className = 'alert alert-danger registration-message';
    messageDiv.innerHTML = `
        <div class="d-flex align-items-center">
            <i class="fas fa-exclamation-circle me-2"></i>
            <span>${message}</span>
        </div>
    `;
    
    insertMessage(messageDiv);
    setTimeout(() => messageDiv.remove(), 5000);
}

function showWarningMessage(message, isRedirecting = false) {
    removeExistingMessages();
    
    const messageDiv = document.createElement('div');
    messageDiv.className = 'alert alert-warning registration-message';
    messageDiv.innerHTML = `
        <div class="d-flex align-items-center">
            <i class="fas fa-exclamation-triangle me-2"></i>
            <span>${message}</span>
        </div>
    `;
    
    insertMessage(messageDiv);
    if (!isRedirecting) {
        setTimeout(() => messageDiv.remove(), 5000);
    }
}

function showSuccessMessage(message, isRedirecting = false) {
    removeExistingMessages();
    
    const messageDiv = document.createElement('div');
    messageDiv.className = 'alert alert-success registration-message';
    messageDiv.innerHTML = `
        <div class="d-flex align-items-center">
            <i class="fas fa-check-circle me-2"></i>
            <span>${message}</span>
        </div>
    `;
    
    insertMessage(messageDiv);
    if (!isRedirecting) {
        setTimeout(() => messageDiv.remove(), 5000);
    }
}

function insertMessage(messageDiv) {
    const form = document.querySelector('form') || document.querySelector('.registration-form');
    if (form && form.parentNode) {
        form.parentNode.insertBefore(messageDiv, form);
    } else {
        // Fallback: insert at top of container
        const container = document.querySelector('.container') || document.querySelector('.card-body') || document.body;
        container.insertBefore(messageDiv, container.firstChild);
    }
}

function removeExistingMessages() {
    const existingMessages = document.querySelectorAll('.registration-message');
    existingMessages.forEach(msg => msg.remove());
}

// Form Event Listener - Auto-attach when page loads
document.addEventListener('DOMContentLoaded', function() {
    const registrationForm = document.querySelector('form') || document.querySelector('#registrationForm');
    
    if (registrationForm) {
        // Remove existing event listeners to avoid duplicates
        registrationForm.removeEventListener('submit', handleFormSubmission);
        registrationForm.addEventListener('submit', handleFormSubmission);
        
        console.log('✅ Registration form handler attached');
    } else {
        console.warn('⚠️ Registration form not found');
    }
});

// Form Submission Handler
async function handleFormSubmission(e) {
    e.preventDefault();
    console.log('📝 Form submission intercepted');
    
    // Get form data from your current form fields
    const formData = {
        name: getFieldValue('name', '[name="name"]', '#name', '.name-input'),
        email: getFieldValue('email', '[name="email"]', '#email', '.email-input'),
        phone: getFieldValue('phone', '[name="phone"]', '#phone', '.phone-input'),
        password: getFieldValue('password', '[name="password"]', '#password', '.password-input'),
        confirmPassword: getFieldValue('confirmPassword', '[name="confirmPassword"]', '#confirmPassword', '.confirm-password-input')
    };
    
    console.log('📋 Form data collected:', {
        name: formData.name,
        email: formData.email,
        phone: formData.phone,
        hasPassword: !!formData.password,
        hasConfirmPassword: !!formData.confirmPassword
    });
    
    // Basic validation
    if (!formData.email || !formData.password) {
        showErrorMessage('Please fill in all required fields.');
        return;
    }
    
    if (formData.confirmPassword && formData.password !== formData.confirmPassword) {
        showErrorMessage('Passwords do not match.');
        return;
    }
    
    // Handle registration
    await handleRegistration(formData);
}

// Helper function to get field values with multiple selectors
function getFieldValue(...selectors) {
    for (let selector of selectors) {
        const element = document.querySelector(selector);
        if (element) {
            return element.value?.trim() || '';
        }
    }
    return '';
}

// Add CSS for message styling
const messageStyles = `
<style id="registration-message-styles">
.registration-message {
    margin-bottom: 20px;
    padding: 15px 20px;
    border-radius: 8px;
    border: none;
    box-shadow: 0 2px 8px rgba(0,0,0,0.1);
    font-size: 14px;
    animation: slideDown 0.3s ease-out;
}

@keyframes slideDown {
    from {
        opacity: 0;
        transform: translateY(-10px);
    }
    to {
        opacity: 1;
        transform: translateY(0);
    }
}

.alert-danger {
    background: linear-gradient(135deg, #fee, #fdd);
    color: #c33;
    border-left: 4px solid #dc3545;
}

.alert-warning {
    background: linear-gradient(135deg, #fff3cd, #ffeaa7);
    color: #856404;
    border-left: 4px solid #ffc107;
}

.alert-success {
    background: linear-gradient(135deg, #d1e7dd, #b2dfdb);
    color: #0f5132;
    border-left: 4px solid #198754;
}

.registration-message .d-flex {
    display: flex !important;
    align-items: center !important;
}

.registration-message .me-2 {
    margin-right: 0.5rem !important;
}
</style>
`;

// Inject CSS styles
if (!document.querySelector('#registration-message-styles')) {
    document.head.insertAdjacentHTML('beforeend', messageStyles);
}

console.log('🚀 Registration fix script loaded successfully!');