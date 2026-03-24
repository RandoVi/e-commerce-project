import { fetchWithRefresh } from "./fetchWithRefresh";
import { parseErrorMessage, logDetailedError } from "../utilities/errorHandler";

export async function loginWithPassword(email: string, password: string, signal?: AbortSignal): Promise<any> {
  try {
    const res = await fetchWithRefresh(
      `/api/auth/login`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ email, password }),
        signal,
      }
    );
    const data = await res.json();
    if (!res.ok) {
      const errorMsg = data.error || data.message || `Failed to login (${res.status})`;
      logDetailedError({ status: res.status, error: errorMsg }, "login");
      throw new Error(errorMsg);
    }
    return data;
  } catch (err) {
    logDetailedError(err, "login");
    const userMessage = parseErrorMessage(err, "login");
    throw new Error(userMessage);
  }
}

export async function verify2FALogin(code: string): Promise<any> {
  try {
    const res = await fetchWithRefresh(
      `/api/2fa/login/verify`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ code }),
      }
    );
    const data = await res.json();
    if (!res.ok) {
      const errorMsg = data.error || data.message || `Failed to verify 2FA (${res.status})`;
      logDetailedError({ status: res.status, error: errorMsg }, "2fa");
      throw new Error(errorMsg);
    }
    return data;
  } catch (err) {
    logDetailedError(err, "2fa");
    const userMessage = parseErrorMessage(err, "2fa");
    throw new Error(userMessage);
  }
}

// Admin Setup APIs
export async function getAdminSetupStatus(): Promise<any> {
  const res = await fetchWithRefresh(
    `/api/admin/setup/status`,
    {
      method: "GET",
      headers: { "Content-Type": "application/json" },
    }
  );
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || "Failed to get setup status");
  return data;
}

export async function setAdminPassword(newPassword: string, confirmPassword: string): Promise<any> {
  try {
    const res = await fetchWithRefresh(
      `/api/admin/setup/password`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ newPassword, confirmPassword }),
      }
    );
    const data = await res.json();
    if (!res.ok) {
      const errorMsg = data.error || data.message || `Failed to set password (${res.status})`;
      logDetailedError({ status: res.status, error: errorMsg }, "passwordSetup");
      throw new Error(errorMsg);
    }
    return data;
  } catch (err) {
    logDetailedError(err, "passwordSetup");
    const userMessage = parseErrorMessage(err, "passwordSetup");
    throw new Error(userMessage);
  }
}

export async function initiate2FASetup(): Promise<any> {
  try {
    const res = await fetchWithRefresh(
      `/api/2fa/setup`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
      }
    );
    const data = await res.json();
    if (!res.ok) {
      const errorMsg = data.error || data.message || `Failed to initiate 2FA (${res.status})`;
      logDetailedError({ status: res.status, error: errorMsg }, "2fa");
      throw new Error(errorMsg);
    }
    return data;
  } catch (err) {
    logDetailedError(err, "2fa");
    const userMessage = parseErrorMessage(err, "2fa");
    throw new Error(userMessage);
  }
}

export async function verify2FASetup(code: string): Promise<any> {
  try {
    const res = await fetchWithRefresh(
      `/api/2fa/setup/verify`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ code }),
      }
    );
    const data = await res.json();
    if (!res.ok) {
      const errorMsg = data.error || data.message || `Failed to verify 2FA (${res.status})`;
      logDetailedError({ status: res.status, error: errorMsg }, "2fa");
      throw new Error(errorMsg);
    }
    return data;
  } catch (err) {
    logDetailedError(err, "2fa");
    const userMessage = parseErrorMessage(err, "2fa");
    throw new Error(userMessage);
  }
}

export async function completeAdminSetup(): Promise<any> {
  try {
    const res = await fetchWithRefresh(
      `/api/admin/setup/complete`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
      }
    );
    const data = await res.json();
    if (!res.ok) {
      const errorMsg = data.error || data.message || `Failed to complete admin setup (${res.status})`;
      logDetailedError({ status: res.status, error: errorMsg }, "adminSetup");
      throw new Error(errorMsg);
    }
    return data;
  } catch (err) {
    logDetailedError(err, "adminSetup");
    const userMessage = parseErrorMessage(err, "adminSetup");
    throw new Error(userMessage);
  }
}

export async function promoteUserToAdmin(userId: number, reason: string): Promise<any> {
  const url = `/api/admin/users/${userId}/promote-to-admin`;
  console.log("[promoteUserToAdmin] Calling endpoint:", url);
  
  try {
    const res = await fetchWithRefresh(url, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ userId, reason }),
    });
    
    console.log("[promoteUserToAdmin] Response status:", res.status, "ok:", res.ok);
    
    if (!res.ok) {
      let data: any = {};
      try {
        data = await res.json();
        console.log("[promoteUserToAdmin] Response JSON:", data);
      } catch (parseErr) {
        console.log("[promoteUserToAdmin] Could not parse response JSON:", parseErr);
      }
      
      const errorMsg = data.error || data.message || `Failed to promote user (${res.status})`;
      logDetailedError({ status: res.status, error: errorMsg }, "adminOperation");
      throw new Error(errorMsg);
    }
    
    const data = await res.json();
    console.log("[promoteUserToAdmin] Success:", data);
    return data;
  } catch (err) {
    logDetailedError(err, "adminOperation");
    const userMessage = parseErrorMessage(err, "adminOperation");
    throw new Error(userMessage);
  }
}

export async function demoteAdminToUser(userId: number, reason: string): Promise<any> {
  const url = `/api/admin/users/${userId}/demote-to-user`;
  console.log("[demoteAdminToUser] Calling endpoint:", url);
  
  try {
    const res = await fetchWithRefresh(url, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ reason }),
    });
    
    console.log("[demoteAdminToUser] Response status:", res.status, "ok:", res.ok);
    
    if (!res.ok) {
      let data: any = {};
      try {
        data = await res.json();
        console.log("[demoteAdminToUser] Response JSON:", data);
      } catch (parseErr) {
        console.log("[demoteAdminToUser] Could not parse response JSON:", parseErr);
      }
      
      const errorMsg = data.error || data.message || `Failed to demote user (${res.status})`;
      logDetailedError({ status: res.status, error: errorMsg }, "adminOperation");
      throw new Error(errorMsg);
    }
    
    const data = await res.json();
    console.log("[demoteAdminToUser] Success:", data);
    return data;
  } catch (err) {
    logDetailedError(err, "adminOperation");
    const userMessage = parseErrorMessage(err, "adminOperation");
    throw new Error(userMessage);
  }
}

export async function getAuditLogs(userId: number): Promise<any> {
  const res = await fetchWithRefresh(
    `/api/admin/users/${userId}/audit-logs`,
    {
      method: "GET",
      headers: { "Content-Type": "application/json" },
    }
  );
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || "Failed to fetch audit logs");
  return data;
}

export async function logout(): Promise<void> {
  // FIRST try to logout on backend (while we still have valid tokens)
  try {
    const res = await fetchWithRefresh(
      `/api/auth/logout`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
      }
    );
    // Log result but don't fail if it doesn't succeed
    if (!res.ok) {
      console.warn("Backend logout returned non-200 status:", res.status);
    }
  } catch (err) {
    console.error("Backend logout failed (non-critical):", err);
    // Continue - client-side cleanup will follow
  }

  // THEN clear client-side storage
  if (typeof window !== 'undefined') {
    // Remove tokens from localStorage
    localStorage.removeItem('token');
    localStorage.removeItem('refreshToken');
    localStorage.removeItem('access_token');
    localStorage.removeItem('refresh_token');
    localStorage.removeItem('2FA_temp_token');
    localStorage.removeItem('adminSetupComplete');
    
    // Clear sessionStorage
    sessionStorage.clear();
    
    // Clear document cookies
    document.cookie.split(";").forEach((c) => {
      const eqPos = c.indexOf("=");
      const name = eqPos > -1 ? c.substr(0, eqPos).trim() : c.trim();
      if (name) {
        document.cookie = `${name}=;expires=Thu, 01 Jan 1970 00:00:00 UTC;path=/;`;
      }
    });
  }

  // Clear cart (best effort)
  try {
    const { clearCart } = await import('./cartService');
    await clearCart();
  } catch (err) {
    console.error("Cart clearing failed (non-critical):", err);
  }
}

export function getGoogleOAuthUrl() {
  return `/api/oauth/google/login`;
}

export function getGithubOAuthUrl() {
  return `/api/oauth/github`;
}
