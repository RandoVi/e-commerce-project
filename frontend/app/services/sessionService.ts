import { fetchWithRefresh } from "./fetchWithRefresh";

export interface SessionVerificationDTO {
  email: string;
  tokenStatus: 'IS_VALID' | 'IS_NOT_VALID' | 'NEEDS_REFRESH';
  message: string;
  roles?: string[];
}

// Session service for checking user session
// Only returns user data if tokenStatus is IS_VALID (actually authenticated)
export async function checkSession(): Promise<SessionVerificationDTO | null> {
  try {
    const response = await fetchWithRefresh(
      `/api/auth/session`,
      {
        method: "GET",
      }
    );
    if (response.ok) {
      const data: SessionVerificationDTO = await response.json();
      // Only return user if actually valid (not guest)
      if (data.tokenStatus === 'IS_VALID' && data.email) {
        return data;
      }
      return null; // Guest user - no authentication
    }
    return null;
  } catch (error) {
    console.error('Session check failed:', error);
    return null;
  }
}