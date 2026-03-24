"use client";


import { useEffect, useState } from "react";
import { usePathname, useRouter } from "next/navigation";
import { FormStatus } from "../../types/types";
import Link from "next/link";
import styles from "../../../styles/auth.module.css";
import RecaptchaForm from "../../components/RecaptchaForm";
import { registerUser } from "../../services/registerService";
import PasswordRequirementsDropdown from "../../components/PasswordRequirements/PasswordRequirementsDropdown";

export default function RegisterPage() {

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const [formStatus, setFormStatus] = useState<FormStatus>({ type: "idle" });

  const [recaptchaToken, setRecaptchaToken] = useState<string | null>(null);
  const [recaptchaVersion, setRecaptchaVersion] = useState<"v2" | "v3">("v3");
  const [recaptchaResetKey, setRecaptchaResetKey] = useState(0);

  const [forceV2, setForceV2] = useState(false);

  const router = useRouter();

  // Check if v2 key is available
  const v2Key = process.env.NEXT_PUBLIC_RECAPTCHA_V2_SITE_KEY;
  // ------------------------------
  // Password Validation
  // ------------------------------
  const validatePassword = (pwd: string): { valid: boolean; errors: string[] } => {
    const errors: string[] = [];

    if (pwd.length < 8) errors.push("Password must be at least 8 characters long");
    if (!/[A-Z]/.test(pwd)) errors.push("Password must contain at least one uppercase letter");
    if (!/[a-z]/.test(pwd)) errors.push("Password must contain at least one lowercase letter");
    if (!/[0-9]/.test(pwd)) errors.push("Password must contain at least one number");
    if (!/[!@#$%^&*]/.test(pwd)) errors.push("Password must contain at least one special character (!@#$%^&*)");

    return { valid: errors.length === 0, errors };
  };

  const validateEmail = (emailVal: string): boolean => {
    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    return emailRegex.test(emailVal);
  };

  // ------------------------------
  // Handle reCAPTCHA token from RecaptchaForm
  // ------------------------------
  const handleToken = (token: string, version: "v2" | "v3") => {
    setRecaptchaToken(token);
    setRecaptchaVersion(version);
    console.log(token, version)
  };

  const resetRegistrationFlow = () => {
    setRecaptchaToken(null);
    setRecaptchaVersion("v3");
    setForceV2(false);
    setRecaptchaResetKey(prev => prev + 1);
  };

  const handleRegister = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSuccess(null);
    setFormStatus({ type: "loading" });

    if (!recaptchaToken) {
      setError("Please complete the CAPTCHA");
      return;
    }
    if (!validateEmail(email)) {
      setError("Please enter a valid email address");
      setFormStatus({ type: "error", message: "Invalid email address" });
      return;
    }
    const passwordValidation = validatePassword(password);
    if (!passwordValidation.valid) {
      setError(passwordValidation.errors.join(". "));
      setFormStatus({ type: "error", message: passwordValidation.errors.join(". ") });
      return;
    }
    if (password !== confirmPassword) {
      setError("Passwords do not match");
      setFormStatus({ type: "error", message: "Passwords do not match" });
      return;
    }

    const controller = new AbortController();
    const timeoutId = setTimeout(() => controller.abort(), 20000);
    try {
      const data = await registerUser({
        email,
        password,
        recaptchaToken,
        recaptchaVersion,
        signal: controller.signal,
      });
      clearTimeout(timeoutId);
      if (data.action === "requiresV2") {
        setForceV2(true);
        resetRegistrationFlow();
        setError("Low reCAPTCHA score, please complete the challenge");
        return;
      }
      if (data.action !== "success") {
        resetRegistrationFlow();
        // Show specific error, but do not lock out user
        setError(data.error || "Registration failed");
        setFormStatus({ type: "error", message: data.error || "Registration failed" });
        return;
      }
      setSuccess("Account created! Redirecting...");
      setFormStatus({ type: "success", message: "Registration successful" });
      setEmail("");
      setPassword("");
      setConfirmPassword("");
      router.push("/");
    } catch (err) {
      clearTimeout(timeoutId);
      resetRegistrationFlow();
      if (err instanceof Error && err.name === "AbortError") {
        setError("Request timeout. Please try again.");
      } else {
        const errorMessage = err instanceof Error ? err.message : "Registration failed. Please try again.";
        setError(errorMessage);
      }
      setFormStatus({ type: "error", message: error || "Registration failed" });
    }
  };

  const loading = formStatus.type === "loading";

  return (
    <div className={styles.authContainer}>
      <div className={styles.authCard}>

        <div className={styles.authHeader}>
          <h1>Create Account</h1>
          <p>Join us and start your outdoor adventure</p>
        </div>

        {success && <div className={styles.successMessage} role="status">{success}</div>}
        {error && <div className={styles.errorMessage} role="alert">{error}</div>}

        <form onSubmit={handleRegister} className={styles.authForm}>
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
          <div className={styles.passwordGroup}>
            <div className={styles.formGroup}>
              <label htmlFor="password">Password</label>
              <input
                type="password"
                id="password"
                name="password"
                placeholder="Create a strong password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
                disabled={loading}
                aria-required="true"
                aria-describedby="passwordRequirements"
              />
            </div>
            <PasswordRequirementsDropdown />
            <div className={styles.formGroup}>
              <label htmlFor="confirmPassword">Confirm Password</label>
              <input
                type="password"
                id="confirmPassword"
                name="confirmPassword"
                placeholder="Confirm your password"
                value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)}
                required
                disabled={loading}
                aria-required="true"
              />
              <RecaptchaForm
                key={recaptchaResetKey}
                onToken={handleToken}
                forceV2={forceV2}
                action="register"
              />
            </div>

            {!forceV2 && v2Key && v2Key.trim() !== "" && (
              <button
                type="button"
                onClick={() => setForceV2(true)}
                className="text-sm text-blue-600 underline"
              >
                V2 Google ReCaptcha
              </button>
            )}
          </div>

          <button type="submit" disabled={loading} className={styles.primaryBtn}>
            {loading ? "Creating Account..." : "Create Account"}
          </button>
        </form>

        <div className={styles.authLinks}>
          <p>Already have an account?</p>
          <Link href="/login" className={styles.authLink}>Sign in</Link>
        </div>

      </div>
    </div>
  );
}
