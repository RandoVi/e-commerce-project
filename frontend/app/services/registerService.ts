import { fetchWithRefresh } from "./fetchWithRefresh";

export interface RegisterResponse {
  action: string;
  error?: string;
}

export async function registerUser({
  email,
  password,
  recaptchaToken,
  recaptchaVersion,
  signal,
}: {
  email: string;
  password: string;
  recaptchaToken: string;
  recaptchaVersion: "v2" | "v3";
  signal?: AbortSignal;
}): Promise<RegisterResponse> {
  const res = await fetchWithRefresh(`/api/auth/register`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ email, password, recaptchaToken, recaptchaVersion }),
    credentials: "include",
    signal,
  });
  let data: RegisterResponse;
  try {
    data = await res.json();
  } catch {
    data = { action: "error", error: "Invalid server response" };
  }
  if (!res.ok) {
    return { action: data.action || "error", error: data.error || "Registration failed" };
  }
  return data;
}

export async function verifyEmailToken(token: string, signal?: AbortSignal): Promise<{ message?: string; error?: string }> {
  const res = await fetchWithRefresh(`/api/auth/email-verification/verify?token=${encodeURIComponent(token)}`, {
    method: "GET",
    credentials: "include",
    signal,
  });
  let data: { message?: string; error?: string } = {};
  try {
    data = await res.json();
  } catch {
    data = { error: "Invalid server response" };
  }
  return data;
}
