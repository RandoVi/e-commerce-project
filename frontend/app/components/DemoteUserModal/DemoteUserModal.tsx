"use client";

import { useState } from "react";
import { demoteAdminToUser } from "../../services/authService";
import styles from "../../../styles/auth.module.css";

interface DemoteUserModalProps {
    userId: number;
    userName: string;
    userEmail: string;
    isOpen: boolean;
    onClose: () => void;
    onSuccess: () => void;
}

export default function DemoteUserModal({
    userId,
    userName,
    userEmail,
    isOpen,
    onClose,
    onSuccess,
}: DemoteUserModalProps) {
    const [reason, setReason] = useState("");
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const [success, setSuccess] = useState<string | null>(null);

    const handleDemote = async (e: React.FormEvent) => {
        e.preventDefault();
        console.log("[DemoteUserModal] Demote button clicked for user:", userId);
        setError(null);
        setSuccess(null);
        setLoading(true);

        try {
            console.log("[DemoteUserModal] Calling demoteAdminToUser...");
            const result = await demoteAdminToUser(userId, reason);
            console.log("[DemoteUserModal] Success response:", result);
            setSuccess(`${result.email} has been demoted to regular user.`);

            setTimeout(() => {
                setReason("");
                setSuccess(null);
                onClose();
                onSuccess();
            }, 2000);
        } catch (err) {
            console.error("[DemoteUserModal] Error caught:", err);
            const errorMsg = err instanceof Error ? err.message : "Failed to demote user";
            console.log("[DemoteUserModal] Setting error state to:", errorMsg);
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
                    <h2>Demote Admin to Regular User</h2>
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
                    <p>You are about to demote the following admin to regular user:</p>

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

                    <form onSubmit={handleDemote}>
                        <div className={styles.formGroup}>
                            <label htmlFor="reason">Reason for Demotion (Optional)</label>
                            <textarea
                                id="reason"
                                value={reason}
                                onChange={(e) => setReason(e.target.value)}
                                placeholder="e.g., 'No longer needs admin access'"
                                disabled={loading}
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
                            <p>⚠️ <strong>Warning:</strong> This user will lose all admin privileges and can no longer access admin settings or management features. This action will be logged in the audit trail.</p>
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
                                disabled={loading}
                                className={styles.submitButton}
                                style={{
                                    backgroundColor: "#ffc107"
                                }}
                            >
                                {loading ? "Demoting..." : "Demote to User"}
                            </button>
                        </div>
                    </form>
                </div>
            </div>
        </div>
    );
}
