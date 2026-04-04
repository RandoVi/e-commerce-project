// fetchWithRefresh.ts
// A fetch wrapper that automatically refreshes tokens and retries once on 401 Unauthorized

export async function fetchWithRefresh(input: RequestInfo, init?: RequestInit, retry = true): Promise<Response> {
  const headers = new Headers(init?.headers || {});

  // Add cache-busting headers for GET requests to prevent browser caching
  const method = (init?.method || 'GET').toUpperCase();
  if (method === 'GET') {
    headers.set('Cache-Control', 'no-cache, no-store, must-revalidate');
    headers.set('Pragma', 'no-cache');
    headers.set('Expires', '0');
  }

  let response = await fetch(input, { ...init, headers, credentials: 'include' });

  if (response.status === 401 && retry) {
    // Try to refresh the token using relative path
    const refreshRes = await fetch(
      `/api/auth/refresh`,
      { method: 'POST', credentials: 'include' }
    );
    if (refreshRes.ok) {
      // Retry the original request once
      response = await fetch(input, { ...init, headers, credentials: 'include' });
    }
  }

  return response;
}
