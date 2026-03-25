"use client"

import styles from "./TwoFactorModal.module.css"
import Image from 'next/image'

export default function TwoFactorSetupModal({
  setupData,
  setupError,
  verificationCode,
  setVerificationCode,
  verifying,
  verify2FASetup,
  cancel2FASetup,
}) {
  return (
    <div className={styles.modalOverlay}>
      <div className={styles.modal}>
        <h2>Set Up Two-Factor Authentication</h2>

        {setupError && (
          <div className={styles.errorMessage}>
            ⚠️ {setupError}
          </div>
        )}

        <div className={styles.setupSteps}>
          <div className={styles.step}>
            <h3>Step 1: Scan QR Code</h3>
            <p>Scan this QR code with your authenticator app (Google Authenticator, Authy, etc.)</p>

            <div className={styles.qrCodeContainer}>
              <Image
                src={`data:image/png;base64,${setupData.qrCodeUri}`}
                alt="2FA QR Code"
                className={styles.qrCode}
                width={160}
                height={160}
              />
            </div>

            <details className={styles.manualEntry}>
              <summary>Can't scan? Enter manually</summary>
              <code className={styles.secretCode}>{setupData.secret}</code>
              <button
                onClick={() => navigator.clipboard.writeText(setupData.secret)}
                className={styles.copyButton}
              >
                Copy
              </button>
            </details>
          </div>

          <div className={styles.step}>
            <h3>Step 2: Verify Code</h3>
            <p>Enter the 6-digit code from your authenticator app</p>

            <form onSubmit={verify2FASetup}>
              <input
                type="text"
                placeholder="000000"
                value={verificationCode}
                onChange={(e) => setVerificationCode(e.target.value)}
                autoFocus
                disabled={verifying}
                className={styles.twoFactorInput}
              />
              <button
                type="submit"
                disabled={verifying || verificationCode.length === 0}
                className={styles.button}
              >
                {verifying ? "Verifying..." : "Verify & Enable"}
              </button>
            </form>
          </div>
        </div>

        <button
          onClick={cancel2FASetup}
          className={styles.textButton}
        >
          Cancel
        </button>
      </div>
    </div>
  );
}