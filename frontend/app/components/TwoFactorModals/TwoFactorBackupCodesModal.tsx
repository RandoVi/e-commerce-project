import styles from "./TwoFactorModal.module.css";
import { useState } from "react";

export interface TwoFactorBackupCodesModalProps {
    setupData: any;
    backupCodes: string[];
    complete2FASetup: () => Promise<void>;
    completing?: boolean;
    error?: string | null;
    autoRedirectCountdown?: number | null;
}

export default function TwoFactorBackupCodesModal({
    setupData,
    backupCodes,
    complete2FASetup,
    completing = false,
    error = null,
    autoRedirectCountdown = null,
}: TwoFactorBackupCodesModalProps) {
    const [copied, setCopied] = useState(false);
    const [hasConfirmed, setHasConfirmed] = useState(false);

    const handleCopy = () => {
        navigator.clipboard.writeText((setupData.backupCodes || []).join("\n"));
        setCopied(true);
        setTimeout(() => setCopied(false), 2000);
    };

    const handleComplete = async () => {
        setHasConfirmed(true);
        await complete2FASetup();
    };

    return (
        <div className={styles.modalOverlay}>
            <div className={styles.modal}>
                <h2>✅ 2FA Enabled Successfully!</h2>
                <p>Save these backup codes in a safe place. You can use them if you lose access to your authenticator.</p>

                {error && (
                    <div className={styles.errorMessage}>⚠️ {error}</div>
                )}

                <div className={styles.backupCodesGrid}>
                    {(setupData.backupCodes || []).map((code: string, index: number) => (
                        <code key={index} className={styles.backupCode}>
                            {code}
                        </code>
                    ))}
                </div>

                <button
                    onClick={handleCopy}
                    className={styles.secondaryButton}
                    disabled={completing}
                >
                    {copied ? "✓ Copied!" : "📋 Copy All Codes"}
                </button>

                <p className={styles.warningText}>
                    ⚠️ These codes will only be shown once!
                </p>

                {autoRedirectCountdown !== null && (
                    <p className={styles.infoText}>
                        🔄 Auto-redirecting in {autoRedirectCountdown} seconds...
                    </p>
                )}

                <button
                    onClick={handleComplete}
                    className={styles.button}
                    disabled={completing}
                >
                    {completing ? "Completing setup..." : "I've Saved My Codes"}
                </button>
            </div>
        </div>
    );
}
