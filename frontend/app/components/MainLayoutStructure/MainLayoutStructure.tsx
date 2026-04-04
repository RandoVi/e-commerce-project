"use client"

import { useState, useEffect } from "react";
import Header from "../Header/Header";
import HeaderResponsive from "../Header/HeaderResponsive";
import Footer from "../Footer/Footer";
import TwoFactorBackupCodesModal from "../TwoFactorModals/TwoFactorBackupCodesModal";
import TwoFactorSetupModal from "../TwoFactorModals/TwoFactorSetupModal";
import { usePathname, useRouter } from "next/navigation";
import { checkSession as fetchSession, type SessionVerificationDTO } from "../../services/sessionService";
import { logout } from "../../services/authService";
import styles from "./MainLayoutStructure.module.css";
import { UserContext } from "./UserContext";
import { fetchWithRefresh } from "../../services/fetchWithRefresh";
interface TwoFactorSetupResponse {
  success: boolean;
  qrCodeUri: string;
  secret: string;
  backupCodes: string[];
  message: string;
}

export default function LayoutContent({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<SessionVerificationDTO | null>(null);
  const [loading, setLoading] = useState(true);
  const router = useRouter();
  const pathname = usePathname();

  const checkSession = async () => {
    setLoading(true);
    const userData = await fetchSession();
    setUser(userData);
    setLoading(false);
  };

  // 2FA Setup State
  const [show2FASetup, setShow2FASetup] = useState(false);
  const [setupData, setSetupData] = useState<TwoFactorSetupResponse | null>(null);
  const [verificationCode, setVerificationCode] = useState("");
  const [verifying, setVerifying] = useState(false);
  const [setupError, setSetupError] = useState<string | null>(null);
  const [showBackupCodes, setShowBackupCodes] = useState(false);


  useEffect(() => {
    checkSession();

  }, [pathname]);


  useEffect(() => {
    if (user && (pathname === "/login" || pathname === "/register")) {
      router.replace("/");
    }
  }, [user, pathname, router]);

  const handleLogout = async () => {
    try {
      // Call logout service which handles both backend logout and client-side cleanup
      await logout();
      setUser(null);
      router.replace("/login?logout=true");
    } catch (err) {
      console.error("Logout failed:", err);
      // Still redirect to login even if logout fails, to prevent access to protected pages
      setUser(null);
      router.replace("/login?logout=true");
    }
  };

  const start2FASetup = async () => {
    setSetupError(null);

    try {
      const response = await fetchWithRefresh(`/api/2fa/setup`, {
        method: "POST",
        credentials: "include",
      });

      const data = await response.json();

      if (!response.ok) {
        throw new Error(data.error || "Failed to start 2FA setup");
      }

      setSetupData(data);
      setShow2FASetup(true);
    } catch (err) {
      const errorMessage = err instanceof Error ? err.message : "2FA setup failed";
      setSetupError(errorMessage);
      console.error("2FA setup:", err);
    }
  };

  const verify2FASetup = async (e: React.FormEvent) => {
    e.preventDefault();
    setVerifying(true);
    setSetupError(null);

    try {
      const response = await fetchWithRefresh(`/api/2fa/setup/verify`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ code: verificationCode }),
        credentials: "include",
      });

      const data = await response.json();

      if (!response.ok) {
        throw new Error(data.error || "Invalid verification code");
      }

      // Show backup codes after successful verification
      setShowBackupCodes(true);
    } catch (err) {
      const errorMessage = err instanceof Error ? err.message : "Verification failed";
      setSetupError(errorMessage);
      setVerificationCode("");
    } finally {
      setVerifying(false);
    }
  };

  const complete2FASetup = async () => {
    setShow2FASetup(false);
    setSetupData(null);
    setVerificationCode("");
    setShowBackupCodes(false);
    checkSession(); // Refresh user state
  };

  const cancel2FASetup = () => {
    setShow2FASetup(false);
    setSetupData(null);
    setVerificationCode("");
    setSetupError(null);
    setShowBackupCodes(false);
  };
  const render2FASetupModal = () => {
    if (!show2FASetup || !setupData) return null;
    return (<TwoFactorSetupModal
      setupData={setupData}
      setupError={setupError}
      verificationCode={verificationCode}
      setVerificationCode={setVerificationCode}
      verifying={verifying}
      verify2FASetup={verify2FASetup}
      cancel2FASetup={cancel2FASetup} />
    );
  }

  const render2FABackupCodesModal = () => {
    if (showBackupCodes && setupData) {
      return (
        <TwoFactorBackupCodesModal
          setupData={setupData}
          backupCodes={setupData.backupCodes}
          complete2FASetup={complete2FASetup} />
      )
    }
  }

  return (
    <UserContext.Provider value={user}>
      <div className={styles.mainLayoutContainer}>
        <a href="#main-content" className={styles.skipLink}>Skip to main content</a>
        <Header
          user={user}
          loading={loading}
          handleLogout={handleLogout}
        />
        <HeaderResponsive
          user={user}
          loading={loading}
          onLogout={handleLogout}
        />
        <main id="main-content" tabIndex={-1} className={styles.mainLayoutContent}>{children}</main>
        {render2FASetupModal()}
        {render2FABackupCodesModal()}
        <Footer />
      </div>
    </UserContext.Provider>
  );
}