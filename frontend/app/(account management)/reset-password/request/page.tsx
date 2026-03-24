"use client";

import { useState } from "react";
import { fetchWithRefresh } from "../../../services/fetchWithRefresh";
import ReCaptchaScripts from "../../../services/reCaptchaScripts";
import styles from "../../../../styles/auth.module.css";

interface ResetPasswordRequestPageProps {
    nonce?: string;
    [key: string]: unknown;
}

export default function ResetPasswordRequestPage({ nonce }: ResetPasswordRequestPageProps) {

    const [email, setEmail] = useState("");
    const [message, setMessage] = useState("");
    const [error, setError] = useState("");
    const handleSubmit = async (e: React.ChangeEvent<HTMLFormElement>) => {
        e.preventDefault();
        setMessage("");
        setError("");

        try {
            const response = await fetchWithRefresh(`/api/password-reset/request`, {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ email })
            })

            const contentType = response.headers?.get("content-type") || "";
            let data: any;
            if (contentType.includes("application/json")) {
                try {
                    data = await response.json();
                } catch (e) {
                    data = await response.text();
                }
            } else {
                data = await response.text();
            }

            if (response.status === 429) {
                setError("Too many requests. Please wait a few minutes before trying again.");
                setTimeout(() => setError(""), 4000);
                return;
            }

            if (response.ok) {
                const messageText = typeof data === "string" ? data : (data?.message ?? JSON.stringify(data));
                setMessage(messageText);
                setEmail("");
                // Reset state to neutral after a short delay
                setTimeout(() => {
                    setMessage("");
                    setError("");
                }, 4000);
            } else {
                const errMsg = typeof data === "string" ? data : (data?.error ?? data?.message ?? "Failed to send reset email. Please try again.");
                setError(errMsg);
                setTimeout(() => setError(""), 4000);
            }
        } catch (error) {
            setError("An error occurred. Please try again.")
            setTimeout(() => setError(""), 4000);
        }

    }

    return (
        <>
            <ReCaptchaScripts nonce={nonce} />
            <div className={styles.authContainer}>
                <div className={styles.authCard}>
                    <div className={styles.authHeader}>
                        <h1>Password Reset</h1>
                        <p>Enter your email to receive a reset link</p>
                    </div>
                    <form onSubmit={handleSubmit} className={styles.authForm}>
                        <div className={styles.formGroup}>
                            <label htmlFor="email">Email Address</label>
                            <input
                                type="email"
                                id="email"
                                name="email"
                                value={email}
                                onChange={(e) => setEmail(e.target.value)}
                                placeholder="Enter your email"
                                required
                                disabled={!!message}
                            />
                        </div>
                        <button type="submit" className={styles.primaryBtn} disabled={!!message}>
                            Send Reset Link
                        </button>
                    </form>
                    {message && (
                        <div className={styles.successMessage} role="status">
                            {message}
                        </div>
                    )}
                    {error && (
                        <div className={styles.errorMessage} role="alert">
                            {error}
                        </div>
                    )}
                </div>
            </div>
        </>
    );
}