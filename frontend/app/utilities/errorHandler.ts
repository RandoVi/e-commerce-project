/**
 * Frontend Error Handler
 * 
 * Translates backend error messages into user-friendly frontend messages
 * while maintaining security best practices
 */

export interface ErrorResponse {
  error?: string;
  message?: string;
  detail?: string;
  code?: string;
}

/**
 * Parse backend error response and return user-friendly message
 */
export function parseErrorMessage(error: unknown, context?: string): string {
  // Handle timeout/abort errors
  if (error instanceof Error && error.name === "AbortError") {
    return "Request timeout. Please check your internet connection and try again.";
  }

  // Handle fetch/network errors
  if (error instanceof TypeError && error.message.includes("Failed to fetch")) {
    return "Connection error. Please check your internet and try again.";
  }

  if (error instanceof Error) {
    const message = error.message || "";

    // Authentication/Login errors
    if (context === "login") {
      return parseLoginError(message);
    }

    // Password reset errors
    if (context === "passwordReset") {
      return parsePasswordResetError(message);
    }

    // 2FA errors
    if (context === "2fa") {
      return parse2FAError(message);
    }

    // Password validation errors (admin setup)
    if (context === "passwordSetup") {
      return parsePasswordSetupError(message);
    }

    // Admin setup errors
    if (context === "adminSetup") {
      return parseAdminSetupError(message);
    }

    // Admin operations (promote/demote)
    if (context === "adminOperation") {
      return parseAdminOperationError(message);
    }

    // OAuth errors
    if (context === "oauth") {
      return parseOAuthError(message);
    }

    return message || "An unexpected error occurred. Please try again.";
  }

  return "An unexpected error occurred. Please try again.";
}

/**
 * Parse login-specific errors
 */
function parseLoginError(message: string): string {
  if (message.includes("Invalid email or password")) {
    return "Invalid email or password. Please check your credentials and try again.";
  }

  if (message.includes("Account is locked")) {
    return "Your account has been locked due to too many failed login attempts. Please try again later or contact support.";
  }

  if (message.includes("Account is disabled")) {
    return "Your account has been disabled. Please contact support for assistance.";
  }

  if (message.includes("Account has expired")) {
    return "Your account has expired. Please contact support.";
  }

  if (message.includes("Password has expired")) {
    return "Your password has expired. Please reset it to continue.";
  }

  if (message.includes("This account uses")) {
    // OAuth account trying to login with password
    const providerMatch = message.match(/This account uses (\w+)/);
    const provider = providerMatch ? providerMatch[1] : "OAuth";
    return `This account is linked to ${provider}. Please use the "${provider} Login" button instead.`;
  }

  if (message.includes("Email cannot be empty")) {
    return "Please enter your email address.";
  }

  if (message.includes("Invalid email format")) {
    return "Please enter a valid email address.";
  }

  return message || "Login failed. Please try again.";
}

/**
 * Parse password reset errors
 */
function parsePasswordResetError(message: string): string {
  if (message.includes("User not found")) {
    return "If an account exists with that email, you will receive a password reset link.";
  }

  if (message.includes("Token is required")) {
    return "Reset link is missing. Please request a new password reset.";
  }

  if (message.includes("Invalid token") || message.includes("Token has expired")) {
    return "This reset link has expired or is invalid. Please request a new password reset.";
  }

  if (message.includes("already been used")) {
    return "This reset link has already been used. Please request a new password reset.";
  }

  if (message.includes("Account is locked")) {
    return "Your account is temporarily locked. Please try again later.";
  }

  if (message.includes("Account is disabled")) {
    return "Your account has been disabled. Please contact support.";
  }

  if (message.includes("too short")) {
    return "Password must be at least 12 characters long.";
  }

  return message || "Password reset failed. Please try again.";
}

/**
 * Parse 2FA-specific errors
 */
function parse2FAError(message: string): string {
  if (message.includes("Invalid 2FA code")) {
    return "The code you entered is invalid or has expired. Please try again or use a backup code.";
  }

  if (message.includes("2FA has not been initiated")) {
    return "Two-factor authentication hasn't been set up yet. Please start the setup process.";
  }

  if (message.includes("2FA required")) {
    return "Your admin account requires two-factor authentication. Please complete the setup.";
  }

  if (message.includes("Backup code")) {
    return "Invalid backup code. Please check the code and try again.";
  }

  if (message.includes("setup is already complete")) {
    return "Two-factor authentication is already enabled for this account.";
  }

  return message || "Two-factor authentication verification failed. Please try again.";
}

/**
 * Parse password setup errors (admin setup)
 */
function parsePasswordSetupError(message: string): string {
  if (message.includes("Passwords do not match")) {
    return "Passwords do not match. Please enter the same password in both fields.";
  }

  if (message.includes("must be at least 12 characters")) {
    return "Password must be at least 12 characters long.";
  }

  if (message.includes("uppercase, lowercase, digit, and special character")) {
    return "Password must contain at least one uppercase letter, one lowercase letter, one number, and one special character.";
  }

  if (message.includes("cannot be empty")) {
    return "Password cannot be empty.";
  }

  if (message.includes("Setup already completed")) {
    return "Your admin setup has already been completed. You cannot reset your password through this flow.";
  }

  return message || "Password validation failed. Please check your password and try again.";
}

/**
 * Parse admin setup errors
 */
function parseAdminSetupError(message: string): string {
  if (message.includes("does not require setup")) {
    return "This account has already completed setup.";
  }

  if (message.includes("Temporary password has expired")) {
    return "Your temporary password has expired. Please contact an administrator for a new one.";
  }

  if (message.includes("Not authenticated")) {
    return "Your session has expired. Please log in again.";
  }

  if (message.includes("User not found")) {
    return "Unable to find your account. Please contact support.";
  }

  return message || "Admin setup failed. Please try again.";
}

/**
 * Parse admin operation errors (promote/demote)
 */
function parseAdminOperationError(message: string): string {
  if (message.includes("Super Admin")) {
    return "Only administrators with full access can perform this action.";
  }

  if (message.includes("cannot demote yourself")) {
    return "You cannot demote your own admin account. Ask another administrator to demote you.";
  }

  if (message.includes("Cannot demote a Super Admin")) {
    return "Super admin accounts cannot be demoted. You need higher permissions.";
  }

  if (message.includes("User is not an admin")) {
    return "This user is not an administrator.";
  }

  if (message.includes("User not found")) {
    return "The specified user could not be found.";
  }

  if (message.includes("2FA required")) {
    return "Your administrative account requires two-factor authentication to be enabled. Please complete 2FA setup first.";
  }

  return message || "The operation could not be completed. Please try again.";
}

/**
 * Parse OAuth errors
 */
function parseOAuthError(message: string): string {
  if (message.includes("OAuth state not found")) {
    return "Your OAuth session has expired. Please try logging in again.";
  }

  if (message.includes("Invalid OAuth state")) {
    return "There was a security validation error. Please try logging in again.";
  }

  if (message.includes("Code exchange failed")) {
    return "Unable to complete OAuth authentication. Please try again or use email/password login.";
  }

  if (message.includes("Invalid ID token format")) {
    return "There was an error validating your identity. Please try again.";
  }

  return message || "OAuth login failed. Please try again or use email/password login.";
}

/**
 * Get error context from current page/action
 */
export function getErrorContext(pathname?: string): string {
  if (!pathname) return "";

  if (pathname.includes("/login")) return "login";
  if (pathname.includes("/reset-password")) return "passwordReset";
  if (pathname.includes("/admin/setup")) return "adminSetup";
  if (pathname.includes("/admin")) return "adminOperation";
  if (pathname.includes("/account")) return "accountManagement";

  return "";
}

/**
 * Extract detailed error information for debugging (log only, don't show to user)
 */
export function logDetailedError(error: unknown, context?: string): void {
  if (typeof window !== "undefined") {
    const timestamp = new Date().toISOString();
    const contextStr = context ? ` [${context}]` : "";
    
    // Convert error to serializable format
    let errorInfo: any = error;
    
    if (error instanceof Error) {
      errorInfo = {
        name: error.name,
        message: error.message,
        stack: error.stack,
      };
      // Include any custom properties
      Object.getOwnPropertyNames(error).forEach((prop) => {
        if (prop !== 'name' && prop !== 'message' && prop !== 'stack') {
          errorInfo[prop] = (error as any)[prop];
        }
      });
    } else if (typeof error === 'object' && error !== null) {
      errorInfo = { ...error };
    } else if (typeof error === 'string') {
      errorInfo = error;
    }
    
    console.error(`[${timestamp}]${contextStr}`, errorInfo);
  }
}
