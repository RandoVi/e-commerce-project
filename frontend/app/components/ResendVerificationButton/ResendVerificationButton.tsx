import { useState } from "react";
import { fetchWithRefresh } from '../../services/fetchWithRefresh';
import styles from "./ResendVerificationButton.module.css";

export default function ResendVerificationButton({ email }: { email: string }) {
  const [status, setStatus] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const handleResend = async () => {
    setLoading(true);
    setStatus(null);
    try {
      const response = await fetchWithRefresh(
        `/api/auth/email-verification/resend?email=${encodeURIComponent(email)}`,
        {
          method: "POST",
        }
      );
      if (response.ok) {
        setStatus("Verification email sent.");
      } else {
        setStatus("Failed to resend verification email.");
      }
    } catch {
      setStatus("Error sending verification email.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className={styles.container}>
      <button className={styles.button} onClick={handleResend} disabled={loading}>
        {loading ? "Sending..." : "Resend Verification Email"}
      </button>
      {status && (
        <div className={status.includes("sent") ? styles.success : styles.error}>{status}</div>
      )}
    </div>
  );
}
