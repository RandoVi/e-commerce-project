"use client"

import { useState, useEffect, useCallback } from "react";
import { useRouter } from "next/navigation";
import {
    getAdminSetupStatus,
    setAdminPassword,
    initiate2FASetup,
    verify2FASetup,
    completeAdminSetup
} from "../../../services/authService";
import { parseErrorMessage, logDetailedError } from "../../../utilities/errorHandler";
import TwoFactorSetupModal from "../../../components/TwoFactorModals/TwoFactorSetupModal";
import TwoFactorBackupCodesModal from "../../../components/TwoFactorModals/TwoFactorBackupCodesModal";
import styles from "../../../../styles/auth.module.css";

type SetupStep = "password" | "2fa" | "complete";

export default function AdminSetupPage() {
    const router = useRouter();
    const [currentStep, setCurrentStep] = useState<SetupStep>("password");
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const [success, setSuccess] = useState<string | null>(null);

    // Password state
    const [newPassword, setNewPassword] = useState("");
    const [confirmPassword, setConfirmPassword] = useState("");
    const [passwordStrength, setPasswordStrength] = useState(0);

    // 2FA state
    const [setupData, setSetupData] = useState<any>(null);
    const [verificationCode, setVerificationCode] = useState("");
    const [setupError, setSetupError] = useState<string | null>(null);
    const [verifying, setVerifying] = useState(false);
    const [autoRedirectCountdown, setAutoRedirectCountdown] = useState<number | null>(null);

    // Define handleComplete2FASetup early so it can be used in useEffect
    const handleComplete2FASetup = useCallback(async () => {
        try {
            console.log("[AdminSetup] Calling completeAdminSetup()...");
            setLoading(true);
            setError(null);
            const response = await completeAdminSetup();
            console.log("[AdminSetup] completeAdminSetup() succeeded:", response);

            if (!response.setupRequired) {
                setSuccess("✓ Setup complete! Redirecting to admin dashboard...");
                // Give user a brief moment to see the success message, then redirect
                setTimeout(() => {
                    console.log("[AdminSetup] Redirecting to /admin...");
                    router.push("/admin");
                }, 800);
            } else {
                // This shouldn't happen if backend is working correctly
                setError("Setup completion failed. Please try again.");
                setLoading(false);
            }
        } catch (err: any) {
            console.error("[AdminSetup] completeAdminSetup() failed:", err);
            logDetailedError(err, "adminSetup");
            const userMessage = parseErrorMessage(err, "adminSetup");
            setError(userMessage);
            setLoading(false);
        }
    }, [router]);


    useEffect(() => {
        import("../../../services/sessionService").then(({ checkSession }) => {
            checkSession().then(async session => {
                if (!session) router.replace("/login");
                else {
                    try {
                        const status = await getAdminSetupStatus();
                        if (!status.setupRequired) router.push("/admin");
                    } catch (err) {
                        logDetailedError(err, "adminSetup");
                    }
                }
            });
        });
    }, [router]);

    // Auto-redirect after backup codes are shown (complete step)

    useEffect(() => {
        if (currentStep === "complete" && setupData?.backupCodes && !loading) {
            const countdownStart = 60; // seconds
            let countdown = countdownStart;
            setAutoRedirectCountdown(countdown);

            const timer = setInterval(() => {
                countdown--;
                setAutoRedirectCountdown(countdown);

                if (countdown <= 0) {
                    clearInterval(timer);
                    console.log("[AdminSetup] Auto-redirecting after backup codes confirmation (20s countdown complete)...");
                    handleComplete2FASetup();
                }
            }, 1000);

            return () => clearInterval(timer);
        }
    }, [currentStep, setupData?.backupCodes, loading, handleComplete2FASetup]);

    const checkSetupStatus = async () => {
        try {
            const status = await getAdminSetupStatus();
            if (!status.setupRequired) {
                router.push("/admin");
            }
        } catch (err) {
            logDetailedError(err, "adminSetup");
            const userMessage = parseErrorMessage(err, "adminSetup");
            console.error("Failed to check setup status:", userMessage);
        }
    };

    const calculatePasswordStrength = (pwd: string) => {
        let strength = 0;
        if (pwd.length >= 12) strength++;
        if (pwd.match(/[A-Z]/)) strength++;
        if (pwd.match(/[a-z]/)) strength++;
        if (pwd.match(/\d/)) strength++;
        if (pwd.match(/[!@#$%^&*()_+\-=\[\]{};':"\\|,.<>?/]/)) strength++;
        setPasswordStrength(strength);
    };

    const handlePasswordChange = (pwd: string) => {
        setNewPassword(pwd);
        calculatePasswordStrength(pwd);
    };

    const handlePasswordSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        setError(null);
        setLoading(true);

        if (newPassword !== confirmPassword) {
            setError("Passwords do not match. Please enter the same password in both fields.");
            setLoading(false);
            return;
        }

        if (newPassword.length < 12) {
            setError("Password must be at least 12 characters long.");
            setLoading(false);
            return;
        }

        try {
            await setAdminPassword(newPassword, confirmPassword);
            setSuccess("Password set successfully! Now let's set up 2FA.");

            // Initiate 2FA setup
            setTimeout(async () => {
                try {
                    const data = await initiate2FASetup();
                    setSetupData(data);
                    setCurrentStep("2fa");
                    setSuccess(null);
                } catch (err) {
                    logDetailedError(err, "2fa");
                    const userMessage = parseErrorMessage(err, "2fa");
                    setError(userMessage);
                }
            }, 1500);
        } catch (err) {
            logDetailedError(err, "passwordSetup");
            const userMessage = parseErrorMessage(err, "passwordSetup");
            setError(userMessage);
        } finally {
            setLoading(false);
        }
    };

    const handleVerify2FASetup = async (e: any) => {
        e.preventDefault();
        setVerifying(true);
        setSetupError(null);

        try {
            const data = await verify2FASetup(verificationCode);
            console.log("[AdminSetup] verify2FASetup succeeded:", data);

            // Keep the existing setupData (which has backup codes) and merge with verification response
            setSetupData((prevData: any) => ({
                ...prevData,
                ...data,
                // Ensure backup codes are preserved
                backupCodes: prevData?.backupCodes || data.backupCodes
            }));

            setVerificationCode("");
            // Move to complete step to show backup codes
            setCurrentStep("complete");
        } catch (err: any) {
            logDetailedError(err, "2fa");
            const userMessage = parseErrorMessage(err, "2fa");
            setSetupError(userMessage);
            setVerificationCode("");
        } finally {
            setVerifying(false);
        }
    };

    // Show 2FA setup modal (QR code for scanning)
    if (currentStep === "2fa" && setupData) {
        return (
            <TwoFactorSetupModal
                setupData={setupData}
                setupError={setupError}
                verificationCode={verificationCode}
                setVerificationCode={setVerificationCode}
                verifying={verifying}
                verify2FASetup={handleVerify2FASetup}
                cancel2FASetup={() => {
                    setCurrentStep("password");
                    setSetupData(null);
                    setVerificationCode("");
                    setSetupError(null);
                }}
            />
        );
    }

    // Show backup codes modal after 2FA verification (only on complete step)
    if (currentStep === "complete" && setupData?.backupCodes) {
        return (
            <TwoFactorBackupCodesModal
                setupData={setupData}
                backupCodes={setupData.backupCodes}
                complete2FASetup={handleComplete2FASetup}
                completing={loading}
                error={error === null ? undefined : error}
                autoRedirectCountdown={autoRedirectCountdown === null ? undefined : autoRedirectCountdown}
            />
        );
    }

    // Password setup step
    return (
        <div className={styles.container}>
            <div className={styles.authCard}>
                <h1>Admin Account Setup</h1>
                <p className={styles.subtitle}>Set your password to access the admin dashboard</p>

                {error && (
                    <div className={styles.errorMessage} role="alert">
                        {error}
                    </div>
                )}
                {success && (
                    <div className={styles.successMessage} role="status">
                        {success}
                    </div>
                )}

                <form onSubmit={handlePasswordSubmit} className={styles.form}>
                    <h2>Step 1: Set Your Admin Password</h2>
                    <p>Create a strong password to replace your temporary one.</p>

                    <div className={styles.formGroup}>
                        <label htmlFor="newPassword">New Password</label>
                        <input
                            id="newPassword"
                            type="password"
                            value={newPassword}
                            onChange={(e) => handlePasswordChange(e.target.value)}
                            placeholder="Enter new password"
                            disabled={loading}
                            required
                        />
                        <div className={styles.passwordStrength}>
                            <div className={styles.strengthBar}>
                                <div
                                    className={`${styles.strengthFill} ${passwordStrength === 1 ? styles.weak :
                                        passwordStrength === 2 ? styles.fair :
                                            passwordStrength === 3 ? styles.good :
                                                passwordStrength === 4 ? styles.strong :
                                                    passwordStrength === 5 ? styles.veryStrong : ""
                                        }`}
                                    style={{ width: `${(passwordStrength / 5) * 100}%` }}
                                />
                            </div>
                            <small>
                                Requirements: Min 12 chars, uppercase, lowercase, number, special char
                            </small>
                        </div>
                    </div>

                    <div className={styles.formGroup}>
                        <label htmlFor="confirmPassword">Confirm Password</label>
                        <input
                            id="confirmPassword"
                            type="password"
                            value={confirmPassword}
                            onChange={(e) => setConfirmPassword(e.target.value)}
                            placeholder="Confirm password"
                            disabled={loading}
                            required
                        />
                    </div>

                    <button
                        type="submit"
                        disabled={loading || newPassword.length < 12}
                        className={styles.submitButton}
                    >
                        {loading ? "Setting password..." : "Continue to 2FA Setup"}
                    </button>
                </form>
            </div>
        </div>
    );
}
