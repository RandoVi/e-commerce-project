// fetchWithRefresh.ts
// A fetch wrapper that automatically refreshes tokens and retries once on 401 Unauthorized

export async function fetchWithRefresh(input: RequestInfo, init?: RequestInit, retry = true): Promise<Response> {
  const headers = new Headers(init?.headers || {});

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
