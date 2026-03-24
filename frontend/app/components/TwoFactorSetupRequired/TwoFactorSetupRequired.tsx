'use client';

import { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import { initiate2FASetup, verify2FASetup, completeAdminSetup } from '../../services/authService';
import TwoFactorSetupModal from '../TwoFactorModals/TwoFactorSetupModal';
import TwoFactorBackupCodesModal from '../TwoFactorModals/TwoFactorBackupCodesModal';
import styles from './TwoFactorSetupRequired.module.css';

/**
 * Component shown when admin needs to set up 2FA before accessing admin pages
 * 
 * Flow:
 * 1. Admin tries to access /admin page
 * 2. Backend returns 403: "2FA required"
 * 3. Frontend detects 403 and redirects here
 * 4. This component displays modals to guide admin through 2FA setup
 * 5. Once complete, redirects to admin dashboard
 */
export default function TwoFactorSetupRequired() {
    const router = useRouter();
    const [isLoading, setIsLoading] = useState(false);
    const [error, setError] = useState('');
    const [show2FASetup, setShow2FASetup] = useState(false);
    const [showBackupCodes, setShowBackupCodes] = useState(false);
    const [setupData, setSetupData] = useState<any>(null);
    const [setupError, setSetupError] = useState<string | null>(null);
    const [verificationCode, setVerificationCode] = useState("");
    const [verifying, setVerifying] = useState(false);

    const handleStartSetup = async () => {
        setIsLoading(true);
        setError('');

        try {
            const data = await initiate2FASetup();
            setSetupData(data);
            setShow2FASetup(true);
        } catch (err: any) {
            setError(err.message || 'Failed to start 2FA setup');
        } finally {
            setIsLoading(false);
        }
    };

    const handleVerify2FASetup = async (e: any) => {
        e.preventDefault();
        setVerifying(true);
        setSetupError(null);

        try {
            const data = await verify2FASetup(verificationCode);
            setShow2FASetup(false);
            setSetupData(data);
            setShowBackupCodes(true);
            setVerificationCode("");
        } catch (err: any) {
            setSetupError(err.message || "Verification failed");
            setVerificationCode("");
        } finally {
            setVerifying(false);
        }
    };

    const handleComplete2FASetup = async () => {
        try {
            setIsLoading(true);
            await completeAdminSetup();
            setShowBackupCodes(false);
            setSetupData(null);
            // Redirect to admin dashboard after setup complete
            router.push('/admin');
        } catch (err: any) {
            setError(err.message || "Failed to complete setup");
        } finally {
            setIsLoading(false);
        }
    };

    useEffect(() => {
        // Log that admin was required to set up 2FA
        console.log('[2FA Enforcement] Admin account requires 2FA setup before accessing admin tools');
    }, []);

    // If modals are shown, display them instead of the info card
    if (show2FASetup && setupData) {
        return (
            <TwoFactorSetupModal
                setupData={setupData}
                setupError={setupError}
                verificationCode={verificationCode}
                setVerificationCode={setVerificationCode}
                verifying={verifying}
                verify2FASetup={handleVerify2FASetup}
                cancel2FASetup={() => {
                    setShow2FASetup(false);
                    setSetupData(null);
                    setVerificationCode("");
                    setSetupError(null);
                }}
            />
        );
    }

    if (showBackupCodes && setupData) {
        return (
            <TwoFactorBackupCodesModal
                setupData={setupData}
                backupCodes={setupData.backupCodes}
                complete2FASetup={handleComplete2FASetup}
            />
        );
    }

    return (
        <div className={styles.container}>
            <div className={styles.card}>
                <div className={styles.icon}>🔐</div>

                <h1>Two-Factor Authentication Required</h1>

                <p className={styles.description}>
                    As an administrator, you <strong>must enable two-factor authentication (2FA)</strong>
                    to access the admin dashboard and management tools.
                </p>

                <div className={styles.benefits}>
                    <h3>Benefits of 2FA:</h3>
                    <ul>
                        <li>✓ Protects your admin account from unauthorized access</li>
                        <li>✓ Secures all customer data and business information</li>
                        <li>✓ Meets security compliance requirements</li>
                        <li>✓ Required by platform policy</li>
                    </ul>
                </div>

                {error && <div className={styles.error}>{error}</div>}

                <button
                    onClick={handleStartSetup}
                    disabled={isLoading}
                    className={styles.button}
                >
                    {isLoading ? 'Starting Setup...' : 'Set Up 2FA Now'}
                </button>

                <p className={styles.info}>
                    You'll be guided through setting up an authenticator app (Google Authenticator, Authy, Microsoft Authenticator, etc.)
                </p>

                <p className={styles.warning}>
                    ⚠️ <strong>Note:</strong> You cannot access admin tools until 2FA is enabled.
                    This is required for security of your platform and customer data.
                </p>
            </div>
        </div>
    );
}
