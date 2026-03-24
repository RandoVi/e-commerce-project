'use client';

import { useSearchParams, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { fetchWithRefresh } from "../../../services/fetchWithRefresh";
import ReCaptchaScripts from "../../../services/reCaptchaScripts";
import styles from "../../../../styles/auth.module.css";



export default function ResetPassword({ nonce }: { nonce?: string }) {

    const router = useRouter();
    const searchParams = useSearchParams();
    const token = searchParams.get("token");
    const [newPassword, setNewPassword] = useState("");
    const [confirmPassword, setConfirmPassword] = useState("");
    const [passwordStrength, setPasswordStrength] = useState("");
    const [isValid, setIsValid] = useState(false);
    const [formError, setFormError] = useState("");
    const [showRequirements, setShowRequirements] = useState(true);
    const passwordRequirements = [
        "At least 8 characters",
        "At least one uppercase letter",
        "At least one lowercase letter",
        "At least one number",
        "At least one special character (!@#$%^&*)"
    ];

    //Check if the token is valid before giving the form
    useEffect(() => {
        fetchWithRefresh(`/api/password-reset/verify`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ token })
        })
            .then(res => res.json())
            .then(data => setIsValid(data.valid));
    }, [token]);

    const handleSubmit = async (e: React.FormEvent<HTMLFormElement>) => {
        e.preventDefault();
        setFormError("");
        setShowRequirements(false);
        if (newPassword !== confirmPassword) {
            setFormError("Passwords do not match.");
            return;
        }
        if (checkStrength(newPassword) !== "Strong") {
            setFormError("Password does not meet requirements.");
            setShowRequirements(true);
            return;
        }
        const response = await fetchWithRefresh(`/api/password-reset/confirm`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ token, newPassword })
        })
        if (response.status === 429) {
            setFormError("Too many requests. Please wait a few minutes before trying again.");
            setTimeout(() => {
                router.push('/login');
            }, 4000);
            return;
        }
        if (response.ok) {
            router.push('/login?message=Password reset successful');
        }
    }
    const checkStrength = (pwd: string) => {
        let score = 0;
        if (pwd.length >= 8) score++;
        if (/[A-Z]/.test(pwd)) score++;
        if (/[a-z]/.test(pwd)) score++;
        if (/[0-9]/.test(pwd)) score++;
        if (/[!@#$%^&*]/.test(pwd)) score++;
        if (score === 5) return "Strong";
        if (score >= 3) return "Medium";
        return "Weak";
    };
    if (!isValid) {
        return (
            <div className={styles.authContainer}>
                <div className={styles.authCard}>
                    <div className={styles.authHeader}>
                        <h1>Password Reset</h1>
                        <p>Invalid or expired token</p>
                    </div>
                    <div className={styles.errorMessage} role="alert">
                        Invalid or expired token
                    </div>
                </div>
            </div>
        );
    }

    return (
        <>
            <ReCaptchaScripts nonce={nonce} />
            <div className={styles.authContainer}>
                <div className={styles.authCard}>
                    <div className={styles.authHeader}>
                        <h1>Set New Password</h1>
                        <p>Enter your new password below</p>
                    </div>
                    <form onSubmit={handleSubmit} className={styles.authForm}>
                        <div className={styles.formGroup}>
                            <label htmlFor="newPassword">New Password</label>
                            <input
                                type="password"
                                id="newPassword"
                                name="newPassword"
                                value={newPassword}
                                onChange={e => {
                                    setNewPassword(e.target.value);
                                    setPasswordStrength(checkStrength(e.target.value));
                                    setFormError("");
                                }}
                                placeholder="Enter new password"
                                required
                            />
                            <div style={{ fontSize: "0.9rem", color: passwordStrength === "Strong" ? "#2e7d32" : passwordStrength === "Medium" ? "#1976d2" : "#b91c1c" }}>
                                Password strength: {passwordStrength || ""}
                            </div>
                            <button type="button" className={styles.secondaryBtn} style={{ marginTop: '8px' }} onClick={() => setShowRequirements(!showRequirements)}>
                                {showRequirements ? "Hide Password Requirements" : "Show Password Requirements"}
                            </button>
                            {showRequirements && (
                                <ul style={{ marginTop: '8px', fontSize: '0.95rem', color: '#374151' }}>
                                    {passwordRequirements.map((req, idx) => (
                                        <li key={idx}>{req}</li>
                                    ))}
                                </ul>
                            )}
                        </div>
                        <div className={styles.formGroup}>
                            <label htmlFor="confirmPassword">Confirm New Password</label>
                            <input
                                type="password"
                                id="confirmPassword"
                                name="confirmPassword"
                                value={confirmPassword}
                                onChange={e => {
                                    setConfirmPassword(e.target.value);
                                    setFormError("");
                                }}
                                placeholder="Confirm new password"
                                required
                            />
                        </div>
                        {formError && (
                            <div className={styles.errorMessage} role="alert">
                                {formError}
                            </div>
                        )}
                        <button type="submit" className={styles.primaryBtn}>
                            Reset Password
                        </button>
                    </form>
                </div>
            </div>
        </>
    );
}
