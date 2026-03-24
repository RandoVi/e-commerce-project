"use client";

import { useState } from "react";
import { promoteUserToAdmin } from "../../services/authService";
import styles from "../../../styles/auth.module.css";

interface PromoteUserModalProps {
    userId: number;
    userName: string;
    userEmail: string;
    isOpen: boolean;
    twoFactorStatus?: string;
    onClose: () => void;
    onSuccess: () => void;
}

export default function PromoteUserModal({
    userId,
    userName,
    userEmail,
    isOpen,
    twoFactorStatus,
    onClose,
    onSuccess,
}: PromoteUserModalProps) {
    const [reason, setReason] = useState("");
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const [success, setSuccess] = useState<string | null>(null);

    const isTwoFactorEnabled = twoFactorStatus === "ENABLED";

    const handlePromote = async (e: React.FormEvent) => {
        e.preventDefault();
        console.log("[PromoteUserModal] Promote button clicked for user:", userId);
        setError(null);
        setSuccess(null);
        setLoading(true);

        if (!reason.trim()) {
            setError("Please provide a reason for the promotion");
            setLoading(false);
            return;
        }

        try {
            console.log("[PromoteUserModal] Calling promoteUserToAdmin...");
            const result = await promoteUserToAdmin(userId, reason);
            console.log("[PromoteUserModal] Success response:", result);
            setSuccess(`${result.email} has been promoted to admin! They'll need to complete setup on their next login.`);

            setTimeout(() => {
                setReason("");
                setSuccess(null);
                onClose();
                onSuccess();
            }, 2000);
        } catch (err) {
            console.error("[PromoteUserModal] Error caught:", err);
            const errorMsg = err instanceof Error ? err.message : "Failed to promote user";
            console.log("[PromoteUserModal] Setting error state to:", errorMsg);
            setError(errorMsg);
        } finally {
            setLoading(false);
        }
    };

    if (!isOpen) return null;

    return (
        <div className={styles.modal} role="dialog" aria-modal="true">
            <div className={styles.modalContent} style={{ maxWidth: "500px" }}>
                <div className={styles.modalHeader}>
                    <h2>Promote User to Admin</h2>
                    <button
                        type="button"
                        className={styles.closeButton}
                        onClick={onClose}
                        aria-label="Close modal"
                    >
                        ✕
                    </button>
                </div>

                <div className={styles.modalBody}>
                    <p>You are about to promote the following user to admin:</p>

                    <div className={styles.userInfo} style={{
                        backgroundColor: "#f5f5f5",
                        padding: "1rem",
                        borderRadius: "4px",
                        marginBottom: "1rem"
                    }}>
                        <p><strong>Name:</strong> {userName}</p>
                        <p><strong>Email:</strong> {userEmail}</p>
                    </div>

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

                    {!isTwoFactorEnabled && (
                        <div className={styles.errorMessage} role="alert" style={{ marginBottom: "1rem" }}>
                            <strong>⚠️ Cannot Promote:</strong> User must have 2FA enabled to be promoted to admin. Current status: {twoFactorStatus || "DISABLED"}
                        </div>
                    )}

                    <form onSubmit={handlePromote}>
                        <div className={styles.formGroup}>
                            <label htmlFor="reason">Reason for Promotion *</label>
                            <textarea
                                id="reason"
                                value={reason}
                                onChange={(e) => setReason(e.target.value)}
                                placeholder="e.g., 'Needs product management access to manage inventory'"
                                disabled={loading || !isTwoFactorEnabled}
                                required
                                rows={4}
                                style={{
                                    width: "100%",
                                    padding: "0.5rem",
                                    fontFamily: "inherit",
                                    border: "1px solid #ddd",
                                    borderRadius: "4px"
                                }}
                            />
                        </div>

                        <div className={styles.infoBox} style={{ marginBottom: "1rem" }}>
                            <p>✓ <strong>Note:</strong> Promoted users will use their original password with 2FA authentication. No temporary password will be issued.</p>
                        </div>

                        <div className={styles.modalFooter} style={{
                            display: "flex",
                            gap: "0.5rem",
                            justifyContent: "flex-end"
                        }}>
                            <button
                                type="button"
                                onClick={onClose}
                                disabled={loading}
                                className={styles.secondaryButton}
                            >
                                Cancel
                            </button>
                            <button
                                type="submit"
                                disabled={loading || !reason.trim() || !isTwoFactorEnabled}
                                className={styles.submitButton}
                                style={{
                                    backgroundColor: "#dc3545"
                                }}
                            >
                                {loading ? "Promoting..." : "Promote to Admin"}
                            </button>
                        </div>
                    </form>
                </div>
            </div>
        </div>
    );
}
