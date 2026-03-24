"use client"

import { useState, useEffect } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import { FormStatus } from "../../types/types";
import Link from "next/link";
import styles from "../../../styles/auth.module.css";
import { loginWithPassword, verify2FALogin, getGoogleOAuthUrl } from "../../services/authService";
import { getCart, mergeCart } from "../../services/cartService";
import { checkSession } from "../../services/sessionService";
import { parseErrorMessage, logDetailedError } from "../../utilities/errorHandler";

export default function LoginPage() {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const router = useRouter();
  const [formStatus, setFormStatus] = useState<FormStatus>({ type: "idle" });
  const searchParams = useSearchParams();
  const logout = searchParams.get("logout");

  // 2FA State
  const [requires2FA, setRequires2FA] = useState(false);
  const [twoFactorCode, setTwoFactorCode] = useState("");
  const [verifying2FA, setVerifying2FA] = useState(false);

  useEffect(() => {
    if (logout) {
      setError(null);
    }
  }, [logout]);

  useEffect(() => {
    const oauthError = searchParams.get("error");
    const oauthDetails = searchParams.get("details");

    if (oauthError === "oauth_failed" && oauthDetails) {
      setError(`OAuth Error: ${decodeURIComponent(oauthDetails)}`);
    }
  }, [searchParams]);

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setFormStatus({ type: "loading" });
    setLoading(true);
    setError(null);
    try {
      const controller = new AbortController();
      const timeoutId = setTimeout(() => controller.abort(), 10000);
      const data = await loginWithPassword(email, password, controller.signal);
      clearTimeout(timeoutId);

      // Check if admin setup is required
      if (data.requiresAdminSetup) {
        setEmail("");
        setPassword("");
        setFormStatus({ type: "idle" });
        setTimeout(() => {
          router.push("/admin/setup");
        }, 100);
        return;
      }

      if (data.requires2FA) {
        setRequires2FA(true);
        setLoading(false);
        setFormStatus({ type: "idle" });
        return;
      }

      // Merge guest cart to user cart after authentication
      try {
        console.log("[Login] Attempting to merge guest cart to user cart...");
        const mergedCart = await mergeCart();
        console.log("[Login] Cart merge successful:", mergedCart);
      } catch (mergeErr) {
        console.warn("[Login] Cart merge failed, continuing with login:", mergeErr);
        // Continue even if merge fails, as it's not critical to login
      }

      // Fetch updated cart and refresh display
      try {
        const cart = await getCart();
        console.log("[Login] Cart loaded after merge:", cart);
        // Dispatch event to notify Header component to refresh cart display
        if (typeof window !== 'undefined') {
          window.dispatchEvent(new CustomEvent('cartUpdated'));
          console.log("[Login] Cart update event dispatched");
        }
      } catch (cartErr) {
        console.warn("[Login] Failed to load cart after merge:", cartErr);
      }

      // Ensure session is updated
      try {
        const session = await checkSession();
        console.log("[Login] Session checked:", session);
      } catch (sessionErr) {
        console.warn("[Login] Failed to check session:", sessionErr);
      }

      setEmail("");
      setPassword("");
      setFormStatus({ type: "idle" });
      setTimeout(() => {
        if (data.roles && data.roles.includes("ADMIN")) {
          router.push("/admin");
        } else {
          router.push("/");
        }
      }, 100);
    } catch (err) {
      if (err instanceof Error && err.name === "AbortError") {
        setError("Request timeout. Please check your internet connection and try again.");
      } else {
        logDetailedError(err, "login");
        const userMessage = parseErrorMessage(err, "login");
        setError(userMessage);
      }
      setFormStatus({ type: "error", message: error || "Login failed" });
    } finally {
      setLoading(false);
    }
  };

  const handleGoogleLogin = () => {
    window.location.href = getGoogleOAuthUrl();
  };

  const handle2FAVerification = async (e: React.FormEvent) => {
    e.preventDefault();
    setVerifying2FA(true);
    setError(null);
    try {
      const data = await verify2FALogin(twoFactorCode);

      // Merge guest cart to user cart after 2FA authentication
      try {
        console.log("[2FA] Attempting to merge guest cart to user cart...");
        const mergedCart = await mergeCart();
        console.log("[2FA] Cart merge successful:", mergedCart);
      } catch (mergeErr) {
        console.warn("[2FA] Cart merge failed, continuing with login:", mergeErr);
      }

      // Fetch updated cart and refresh display
      try {
        const cart = await getCart();
        console.log("[2FA] Cart loaded after merge:", cart);
        // Dispatch event to notify Header component to refresh cart display
        if (typeof window !== 'undefined') {
          window.dispatchEvent(new CustomEvent('cartUpdated'));
          console.log("[2FA] Cart update event dispatched");
        }
      } catch (cartErr) {
        console.warn("[2FA] Failed to load cart after merge:", cartErr);
      }

      setEmail("");
      setPassword("");
      setTwoFactorCode("");
      setRequires2FA(false);
      router.push("/");
    } catch (err) {
      logDetailedError(err, "2fa");
      const userMessage = parseErrorMessage(err, "2fa");
      setError(userMessage);
      setTwoFactorCode("");
    } finally {
      setVerifying2FA(false);
    }
  };

  const cancel2FA = () => {
    setRequires2FA(false);
    setTwoFactorCode("");
    setError(null);
  };

  // 2FA Modal
  if (requires2FA) {
    return (
      <div className={styles.modal} role="dialog" aria-modal="true" aria-labelledby="2fa-title">
        <div className={styles.modalContent}>
          <h2 id="2fa-title">Two-Factor Authentication</h2>
          <p>Enter the 6-digit code from your authenticator app</p>

          {error && (
            <div className={styles.errorMessage} role="alert">
              {error}
            </div>
          )}

          <form onSubmit={handle2FAVerification}>
            <input
              type="text"
              placeholder="000000"
              value={twoFactorCode}
              onChange={(e) => setTwoFactorCode(e.target.value)}
              autoFocus
              disabled={verifying2FA}
              className={styles.twoFactorInput}
              aria-label="2FA or backup code"
            />
            <button
              type="submit"
              disabled={verifying2FA || twoFactorCode.length === 0}
              className={styles.primaryBtn}
            >
              {verifying2FA ? "Verifying..." : "Verify Code"}
            </button>
          </form>

          <p className={styles.backupCodeHint}>
            Lost your device? Use a backup code instead.
          </p>

          <button
            type="button"
            onClick={cancel2FA}
            className={styles.textLink}
          >
            ← Back to login
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className={styles.authContainer}>
      <div className={styles.authCard}>
        <div className={styles.authHeader}>
          <h1>Welcome Back</h1>
          <p>Sign in to your account to continue</p>
        </div>

        {loading && (
          <div className={styles.infoMessage} role="status" aria-live="polite">
            Processing login...
          </div>
        )}

        {error && (
          <div className={styles.errorMessage} role="alert" aria-live="polite">
            {error}
          </div>
        )}

        {logout && (
          <div className={styles.successMessage} role="status">
            You have successfully logged out!
          </div>
        )}

        <form onSubmit={handleLogin} className={styles.authForm}>
          <div className={styles.formGroup}>
            <label htmlFor="email">Email Address</label>
            <input
              type="email"
              id="email"
              name="email"
              placeholder="Enter your email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required
              disabled={loading}
              aria-required="true"
            />
          </div>

          <div className={styles.formGroup}>
            <label htmlFor="password">Password</label>
            <input
              type="password"
              id="password"
              name="password"
              placeholder="Enter your password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
              disabled={loading}
              aria-required="true"
            />
          </div>

          <button
            type="submit"
            disabled={loading}
            className={styles.primaryBtn}
          >
            {loading ? "Signing in..." : "Sign In"}
          </button>
        </form>

        <div className={styles.oauthSection}>
          <div className={styles.divider}>
            <span>or continue with</span>
          </div>

          <div className={styles.oauthButtons}>
            <button
              onClick={() => handleGoogleLogin()}
              disabled={loading}
              type="button"
              className={styles.secondaryBtn}
            >
              <svg width="20" height="20" viewBox="0 0 24 24" aria-hidden="true">
                <path fill="#4285F4" d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z" />
                <path fill="#34A853" d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z" />
                <path fill="#FBBC05" d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z" />
                <path fill="#EA4335" d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z" />
              </svg>
              Continue with Google
            </button>
          </div>
        </div>

        <div className={styles.authLinks}>
          <p>Don&apos;t have an account?</p>
          <Link href="/register" className={styles.authLink}>
            Create an account
          </Link>
        </div>

        <div style={{ textAlign: 'center', marginTop: '1rem' }}>
          <Link href="/reset-password/request" className={styles.textLink}>
            Forgot your password?
          </Link>
        </div>
      </div>
    </div>
  );
}