"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { useRef } from "react";
import {
  getAccount,
  updateAccount,
  updateShippingAddress,
  getTwoFactorStatus,
  enableTwoFactor,
  disableTwoFactor,
  resendVerificationEmail,
} from "../../services/accountService";
import { User, ShippingAddress, TwoFactorStatus } from "../../types/types";
import TwoFactorSetupModal from "../../components/TwoFactorModals/TwoFactorSetupModal";
import TwoFactorBackupCodesModal from "../../components/TwoFactorModals/TwoFactorBackupCodesModal";
import { fetchWithRefresh } from "../../services/fetchWithRefresh";
import { AccountPageSkeleton } from "../../components/SkeletonLoader/SkeletonLoader";
import styles from "./account.module.css";
import Link from "next/link";

export default function Account() {
  const router = useRouter();
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  // Per-field edit states
  const [editField, setEditField] = useState<{ [key: string]: boolean }>({});
  const [editUser, setEditUser] = useState<User | null>(null);
  const [shippingEdit, setShippingEdit] = useState<ShippingAddress | null>(null);
  const [twoFactorStatus, setTwoFactorStatus] = useState<TwoFactorStatus | null>(null);
  const [twoFAActionLoading, setTwoFAActionLoading] = useState(false);
  const [twoFAActionMessage, setTwoFAActionMessage] = useState<string | null>(null);
  const [twoFAPassword, setTwoFAPassword] = useState("");
  const [show2FASetup, setShow2FASetup] = useState(false);
  const [showBackupCodes, setShowBackupCodes] = useState(false);
  const [setupData, setSetupData] = useState<any>(null);
  const [setupError, setSetupError] = useState<string | null>(null);
  const [verificationCode, setVerificationCode] = useState("");
  const [verifying, setVerifying] = useState(false);
  const [showDisableModal, setShowDisableModal] = useState(false);
  const [disableError, setDisableError] = useState<string | null>(null);
  const [showPasswordModal, setShowPasswordModal] = useState<null | 'enable' | 'disable'>(null);
  const [passwordInput, setPasswordInput] = useState("");
  const [passwordError, setPasswordError] = useState<string | null>(null);
  const passwordInputRef = useRef<HTMLInputElement>(null);

   
  useEffect(() => {
    async function fetchData() {
      try {
        const account = await getAccount();
        setUser(account);
        setEditUser(account);
        setShippingEdit(account.shippingAddress || null);
        const status = await getTwoFactorStatus();
        setTwoFactorStatus(status);
      } catch (e: any) {
        router.replace("/");
      } finally {
        setLoading(false);
      }
    }
    fetchData();
  }, [router]);

  // Per-field save handlers
  const handleFieldSave = async (field: keyof User) => {
    if (!editUser) return;
    setLoading(true);
    try {
      await updateAccount({ [field]: editUser[field] });
      const updatedAccount = await getAccount();
      setUser(updatedAccount);
      setEditUser(updatedAccount);
      setEditField((prev) => ({ ...prev, [field]: false }));
    } catch (e: any) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  };

  const handleShippingFieldSave = async (field: keyof ShippingAddress) => {
    if (!shippingEdit) return;
    setLoading(true);
    try {
      await updateShippingAddress({ ...shippingEdit });
      const updatedAccount = await getAccount();
      setUser(updatedAccount);
      setEditUser(updatedAccount);
      setShippingEdit(updatedAccount.shippingAddress || null);
      setEditField((prev) => ({ ...prev, [field]: false }));
    } catch (e: any) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  };

  if (loading) return <AccountPageSkeleton />;
  if (error) return <div style={{ color: "red" }}>{error}</div>;
  if (!user) return <div>No user data.</div>;

  return (
    <div className={styles.accountPage}>
      <div className={styles.accountSection}>
        <span className={styles.accountLabel}>Orders</span>
        <Link href="/account/orders" className={styles.accountButton}>View My Orders</Link>
      </div>
      <div className={styles.accountHeader}>Account Management</div>

      <div className={styles.accountSection}>
        <span className={styles.accountLabel}>Email</span>
        {error && editField.email && <div className={styles.accountError}>{error}</div>}
        {editField.email ? (
          <>
            <input
              className={styles.accountInput}
              value={editUser?.email || ""}
              onChange={e => setEditUser({ ...editUser!, email: e.target.value })}
            />
            <button className={styles.accountButton} onClick={() => handleFieldSave("email")}>Save</button>
            <button className={styles.accountButton} onClick={() => setEditField(prev => ({ ...prev, email: false }))}>Cancel</button>
          </>
        ) : (
          <>
            <span className={styles.accountValue}>{user.email}
              {user.emailVerified ? (
                <span className={styles.accountVerified}>Verified</span>
              ) : (
                <span className={styles.accountUnverified}>Not Verified</span>
              )}
            </span>
            <button className={styles.accountButton} onClick={() => setEditField(prev => ({ ...prev, email: true }))}>Edit</button>
          </>
        )}
        {!user.emailVerified && !editField.email && (
          <button
            className={styles.accountButton}
            onClick={async () => {
              try {
                await resendVerificationEmail(user.email);
                setTwoFAActionMessage("Verification email sent.");
              } catch (err: any) {
                setTwoFAActionMessage(err?.message || "Failed to resend verification email.");
              }
            }}
          >
            Resend Verification Email
          </button>
        )}
        {twoFAActionMessage && (
          <span
            className={
              twoFAActionMessage.includes("Verification email sent")
                ? styles.twoFAActionSuccess
                : styles.twoFAActionError
            }
          >
            {twoFAActionMessage}
          </span>
        )}
      </div>

      <div className={styles.accountSection}>
        <span className={styles.accountLabel}>Name</span>
        {editField.name ? (
          <>
            <input className={styles.accountInput} value={editUser?.name || ""} onChange={(e) => setEditUser({ ...editUser!, name: e.target.value })} />
            <button className={styles.accountButton} onClick={() => handleFieldSave("name")}>Save</button>
            <button className={styles.accountButton} onClick={() => setEditField((prev) => ({ ...prev, name: false }))}>Cancel</button>
          </>
        ) : (
          <>
            <span className={styles.accountValue}>{user.name || "-"}</span>
            <button className={styles.accountButton} onClick={() => setEditField((prev) => ({ ...prev, name: true }))}>Edit</button>
          </>
        )}
      </div>

      <div className={styles.accountSection}>
        <span className={styles.accountLabel}>Shipping Address</span>
        {error && editField.shippingAddress && <div className={styles.accountError}>{error}</div>}
        {editField.shippingAddress ? (
          <>
            <div className={styles.accountEditRow}>
              <input className={styles.accountInput} placeholder="First Name" value={shippingEdit?.firstName || ""} onChange={e => setShippingEdit({ ...shippingEdit!, firstName: e.target.value })} />
              <input className={styles.accountInput} placeholder="Last Name" value={shippingEdit?.lastName || ""} onChange={e => setShippingEdit({ ...shippingEdit!, lastName: e.target.value })} />
            </div>
            <div className={styles.accountEditRow}>
              <input className={styles.accountInput} placeholder="Street" value={shippingEdit?.street || ""} onChange={e => setShippingEdit({ ...shippingEdit!, street: e.target.value })} />
              <input className={styles.accountInput} placeholder="House Number" value={shippingEdit?.houseNumber || ""} onChange={e => setShippingEdit({ ...shippingEdit!, houseNumber: e.target.value })} style={{ maxWidth: '120px' }} />
            </div>
            <div className={styles.accountEditRow}>
              <input className={styles.accountInput} placeholder="Apartment/Unit" value={shippingEdit?.buildingUnit || ""} onChange={e => setShippingEdit({ ...shippingEdit!, buildingUnit: e.target.value })} />
            </div>
            <div className={styles.accountEditRow}>
              <input className={styles.accountInput} placeholder="City/Municipality" value={shippingEdit?.municipality || ""} onChange={e => setShippingEdit({ ...shippingEdit!, municipality: e.target.value })} />
              <input className={styles.accountInput} placeholder="County/State" value={shippingEdit?.county || ""} onChange={e => setShippingEdit({ ...shippingEdit!, county: e.target.value })} />
            </div>
            <div className={styles.accountEditRow}>
              <input className={styles.accountInput} placeholder="Postal Code" value={shippingEdit?.postalCode || ""} onChange={e => setShippingEdit({ ...shippingEdit!, postalCode: e.target.value })} />
              <input className={styles.accountInput} placeholder="Country" value={shippingEdit?.country || ""} onChange={e => setShippingEdit({ ...shippingEdit!, country: e.target.value })} />
            </div>
            <div className={styles.accountEditRow}>
              <input className={styles.accountInput} placeholder="Phone" value={shippingEdit?.phone || ""} onChange={e => setShippingEdit({ ...shippingEdit!, phone: e.target.value })} />
            </div>
            <button className={styles.accountButton} onClick={() => handleShippingFieldSave('shippingAddress' as any)}>Save</button>
            <button className={styles.accountButton} onClick={() => { setEditField(prev => ({ ...prev, shippingAddress: false })); setShippingEdit(user.shippingAddress || null); }}>Cancel</button>
          </>
        ) : (
          <>
            <span className={styles.accountValue}>
              {user.shippingAddress ? (
                <>
                  {user.shippingAddress.firstName || "-"} {user.shippingAddress.lastName || "-"}, {user.shippingAddress.street || "-"} {user.shippingAddress.houseNumber || "-"}, {user.shippingAddress.municipality || "-"}, {user.shippingAddress.county || "-"}, {user.shippingAddress.postalCode || "-"}, {user.shippingAddress.country || "-"}, {user.shippingAddress.phone || "-"}
                </>
              ) : (
                "No shipping address"
              )}
            </span>
            <button className={styles.accountButton} onClick={() => setEditField(prev => ({ ...prev, shippingAddress: true }))}>Edit</button>
          </>
        )}
      </div>

      {/* 2FA status and controls */}
      <div className={styles.accountSection}>
        <span className={styles.accountLabel}>2FA Status</span>
        {disableError && <div className={styles.accountError}>{disableError}</div>}
        <div className={styles.account2FACard}>
          <span
            className={
              `${styles.accountValue} ` +
              (twoFactorStatus === "ENABLED"
                ? styles.twoFAEnabled
                : twoFactorStatus === "PENDING"
                  ? styles.twoFAPending
                  : styles.twoFADisabled)
            }
          >
            {twoFactorStatus === "ENABLED" && "Enabled"}
            {twoFactorStatus === "DISABLED" && "Disabled"}
            {twoFactorStatus === "PENDING" && "Pending Setup"}
          </span>
          <div className={styles.twoFAActions}>
            {twoFactorStatus === "ENABLED" ? (
              <button className={styles.accountButton} onClick={() => { setShowPasswordModal('disable'); setPasswordInput(""); setPasswordError(null); }}>
                Disable 2FA
              </button>
            ) : (
              <button className={styles.accountButton} onClick={() => { setShowPasswordModal('enable'); setPasswordInput(""); setPasswordError(null); }}>
                Enable 2FA
              </button>
            )}
            {twoFAActionMessage && (
              <span
                className={
                  twoFAActionMessage.includes("success")
                    ? styles.twoFAActionSuccess
                    : styles.twoFAActionError
                }
              >
                {twoFAActionMessage}
              </span>
            )}
          </div>
        </div>

        {/* 2FA Setup Modal */}
        {show2FASetup && setupData && (
          <TwoFactorSetupModal
            setupData={setupData}
            setupError={setupError}
            verificationCode={verificationCode}
            setVerificationCode={setVerificationCode}
            verifying={verifying}
            verify2FASetup={async (e: any) => {
              e.preventDefault();
              setVerifying(true);
              setSetupError(null);
              try {
                const res = await fetchWithRefresh(`/api/2fa/setup/verify`, {
                  method: "POST",
                  headers: { "Content-Type": "application/json" },
                  body: JSON.stringify({ code: verificationCode }),
                  credentials: "include",
                });
                const data = await res.json();
                if (!res.ok) throw new Error(data.error || "Invalid verification code");
                setShow2FASetup(false);
                setShowBackupCodes(true);
                setVerificationCode("");
                setTwoFactorStatus("ENABLED");
                setTwoFAActionMessage("2FA enabled successfully.");
              } catch (err: any) {
                setSetupError(err.message || "Verification failed");
                setVerificationCode("");
              } finally {
                setVerifying(false);
              }
            }}
            cancel2FASetup={() => {
              setShow2FASetup(false);
              setSetupData(null);
              setVerificationCode("");
              setSetupError(null);
            }}
          />
        )}
        {/* 2FA Backup Codes Modal */}
        {showBackupCodes && setupData && (
          <TwoFactorBackupCodesModal
            setupData={setupData}
            backupCodes={setupData.backupCodes}
            complete2FASetup={async () => {
              setShowBackupCodes(false);
              setSetupData(null);
            }}
          />
        )}
        {/* 2FA Disable Modal */}
        {showDisableModal && (
          <div className={styles.modalOverlay}>
            <div className={styles.modal}>
              <h2>Disable Two-Factor Authentication</h2>
              {disableError && <div className={styles.errorMessage}>{disableError}</div>}
              <form
                onSubmit={async (e) => {
                  e.preventDefault();
                  setTwoFAActionLoading(true);
                  setDisableError(null);
                  try {
                    await disableTwoFactor(twoFAPassword);
                    setTwoFAActionMessage("2FA disabled successfully.");
                    setTwoFactorStatus("DISABLED");
                    setShowDisableModal(false);
                    setTwoFAPassword("");
                  } catch (err: any) {
                    setDisableError(err.message || "Failed to disable 2FA.");
                  } finally {
                    setTwoFAActionLoading(false);
                  }
                }}
              >
                <input
                  className={styles.accountInput}
                  type="password"
                  placeholder="Password"
                  value={twoFAPassword}
                  onChange={(e) => setTwoFAPassword(e.target.value)}
                  required
                />
                <button className={styles.accountButton} type="submit" disabled={twoFAActionLoading}>
                  {twoFAActionLoading ? "Disabling..." : "Confirm Disable"}
                </button>
                <button type="button" className={styles.accountButton} onClick={() => { setShowDisableModal(false); setDisableError(null); setTwoFAPassword(""); }}>
                  Cancel
                </button>
              </form>
            </div>
          </div>
        )}
        {/* Password Modal for 2FA actions */}
        {showPasswordModal && (
          <div className={styles.modalOverlay}>
            <div className={styles.smallModal}>
              <h2 className={styles.modalTitle}>{showPasswordModal === 'enable' ? 'Enable' : 'Disable'} Two-Factor Authentication</h2>
              <form
                onSubmit={async (e) => {
                  e.preventDefault();
                  setPasswordError(null);
                  setTwoFAActionLoading(true);
                  try {
                    if (showPasswordModal === 'enable') {
                      setSetupError(null);
                      const setup = await enableTwoFactor(passwordInput);
                      setSetupData(setup);
                      setShow2FASetup(true);
                    } else {
                      await disableTwoFactor(passwordInput);
                      setTwoFAActionMessage("2FA disabled successfully.");
                      setTwoFactorStatus("DISABLED");
                    }
                    setShowPasswordModal(null);
                    setPasswordInput("");
                  } catch (err: any) {
                    setPasswordError(err.message || "Authentication failed");
                    if (passwordInputRef.current) passwordInputRef.current.focus();
                  } finally {
                    setTwoFAActionLoading(false);
                  }
                }}
              >
                <input
                  ref={passwordInputRef}
                  className={styles.accountInput}
                  type="password"
                  placeholder="Enter your password"
                  value={passwordInput}
                  onChange={e => setPasswordInput(e.target.value)}
                  required
                  autoFocus
                />
                {passwordError && <div className={styles.accountError}>{passwordError}</div>}
                <div className={styles.modalButtonRow}>
                  <button className={styles.accountButton} type="submit" disabled={twoFAActionLoading}>
                    {twoFAActionLoading ? (showPasswordModal === 'enable' ? 'Enabling...' : 'Disabling...') : (showPasswordModal === 'enable' ? 'Enable 2FA' : 'Disable 2FA')}
                  </button>
                  <button type="button" className={styles.accountButton} onClick={() => { setShowPasswordModal(null); setPasswordInput(""); setPasswordError(null); }}>
                    Cancel
                  </button>
                </div>
              </form>
            </div>
          </div>
        )}
      </div>

    </div>
  );
}
