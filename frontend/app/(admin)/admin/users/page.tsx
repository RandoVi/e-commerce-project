"use client";
import styles from './page.module.css';

import { useEffect, useState } from 'react';
import Link from 'next/link';
import { fetchWithRefresh } from '../../../services/fetchWithRefresh';
import PromoteUserModal from '../../../components/PromoteUserModal/PromoteUserModal';
import DemoteUserModal from '../../../components/DemoteUserModal/DemoteUserModal';
import AuditLogsTable from '../../../components/AuditLogsTable/AuditLogsTable';

interface User {
    id: number;
    email: string;
    firstName: string;
    lastName: string;
    roles: string[];
    enabled: boolean;
    adminTier?: string;
    requiresAdminSetup?: boolean;
    twoFactorEnabled?: boolean;
    twoFactorStatus?: string;
}

export default function AdminUsersPage() {
    const [users, setUsers] = useState<User[]>([]);
    const [loading, setLoading] = useState(true);
    const [showPromoteModal, setShowPromoteModal] = useState(false);
    const [showDemoteModal, setShowDemoteModal] = useState(false);
    const [selectedUser, setSelectedUser] = useState<User | null>(null);
    const [expandedUserLogs, setExpandedUserLogs] = useState<number | null>(null);

    useEffect(() => {
        // Initialize CSRF token by making a GET request
        const initializeCsrf = async () => {
            console.log("[AdminUsersPage] Initializing CSRF token...");
            try {
                await fetchWithRefresh(`/api/admin/users`, {
                    method: 'GET',
                    credentials: 'include'
                });
                console.log("[AdminUsersPage] CSRF initialization complete");
            } catch (err) {
                console.error("[AdminUsersPage] Failed to initialize CSRF:", err);
            }
            // Now fetch the actual users
            fetchUsers();
        };

        initializeCsrf();
    }, []);

    const fetchUsers = async () => {
        try {
            const res = await fetchWithRefresh(`/api/admin/users`);
            const data = await res.json();
            setUsers(data.content || []);
        } catch (error) {
            console.error('Failed to fetch users', error);
        } finally {
            setLoading(false);
        }
    };

    const toggleStatus = async (user: User) => {
        if (confirm(`Are you sure you want to ${user.enabled ? 'disable' : 'enable'} this user?`)) {
            try {
                await fetchWithRefresh(`/api/admin/users/${user.id}/status`, {
                    method: 'PUT',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ enabled: !user.enabled })
                });
                fetchUsers();
            } catch (error) {
                console.error('Failed to update status', error);
            }
        }
    };

    const toggleRole = async (user: User, role: string) => {
        const newRoles = user.roles.includes(role)
            ? user.roles.filter(r => r !== role)
            : [...user.roles, role];

        try {
            await fetchWithRefresh(`/api/admin/users/${user.id}/roles`, {
                method: 'PUT',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ roles: newRoles })
            });
            fetchUsers();
        } catch (error) {
            console.error('Failed to update roles', error);
        }
    };

    const handlePromoteClick = (user: User) => {
        setSelectedUser(user);
        setShowPromoteModal(true);
    };

    const handleDemoteClick = (user: User) => {
        setSelectedUser(user);
        setShowDemoteModal(true);
    };

    const handlePromoteSuccess = () => {
        fetchUsers();
    };

    const handleDemoteSuccess = () => {
        fetchUsers();
    };

    const getAdminTierBadge = (tier?: string) => {
        if (!tier) return null;

        const tierClassMap: Record<string, string> = {
            'SUPER_ADMIN': styles.tierBadgeSuperAdmin,
            'ADMIN': styles.tierBadgeAdmin,
            'USER': styles.tierBadgeUser
        };

        const tierClass = tierClassMap[tier] || styles.tierBadgeUser;

        return (
            <span className={tierClass}>
                {tier.replace(/_/g, ' ')}
            </span>
        );
    };

    const getTwoFactorStatusBadge = (status?: string) => {
        if (!status) return null;

        const statusClassMap: Record<string, string> = {
            'ENABLED': styles.twoFAEnabled,
            'PENDING': styles.twoFAPending,
            'DISABLED': styles.twoFADisabled
        };

        const statusClass = statusClassMap[status] || styles.twoFADisabled;

        return (
            <span className={statusClass}>
                {status === 'ENABLED' ? '✓ Enabled' : status === 'PENDING' ? '⏳ Pending' : '✗ Disabled'}
            </span>
        );
    };

    if (loading) return <div className={styles.loading}>Loading...</div>;

    return (
        <div className={styles.container}>
            <div className={styles.headerNav}>
                <div>
                    <div className={styles.breadcrumb}>
                        <Link href="/admin" className={styles.breadcrumbLink}>
                            Admin
                        </Link>
                        &nbsp;/&nbsp;
                        <span className={styles.breadcrumbCurrent}>Admin Settings</span>
                    </div>
                    <h1 className={styles.heading}>Admin & User Management</h1>
                </div>
                <Link href="/admin" className={styles.backButton}>
                    ← Back to Dashboard
                </Link>
            </div>

            <div className={styles.infoBox}>
                <strong>Admin Tier System:</strong>
                <ul>
                    <li><strong>SUPER_ADMIN:</strong> Cannot be deleted or demoted. Can promote other users to admin.</li>
                    <li><strong>ADMIN:</strong> Can manage orders, products, and promote users. Must complete 2FA setup.</li>
                    <li><strong>USER:</strong> Regular user account. Can be promoted to admin with a reason.</li>
                    <li><strong>SALES:</strong> Operational order-access role for order viewing and fulfillment tasks.</li>
                    <li><strong>SUPPORT:</strong> Customer support role for order assistance and review moderation.</li>
                </ul>
            </div>

            <div className={styles.tableWrapper}>
                <table className={styles.userTable}>
                    <thead>
                        <tr>
                            <th>Name</th>
                            <th>Email</th>
                            <th>Admin Tier</th>
                            <th>Roles</th>
                            <th>2FA Status</th>
                            <th>Account Status</th>
                            <th>Setup</th>
                            <th>Actions</th>
                        </tr>
                    </thead>
                    <tbody>
                        {users.map(user => (
                            <tr key={user.id} className={styles.tableRow}>
                                <td className={styles.tableCell}>{user.firstName} {user.lastName}</td>
                                <td className={styles.tableCell}>{user.email}</td>
                                <td className={styles.tableCell}>
                                    {getAdminTierBadge(user.adminTier)}
                                </td>
                                <td className={styles.tableCell}>
                                    <div className={styles.roles}>
                                        {user.roles.map(role => (
                                            <span key={role} className={styles.roleBadge}>{role}</span>
                                        ))}
                                    </div>
                                </td>
                                <td className={styles.tableCell}>
                                    {getTwoFactorStatusBadge(user.twoFactorStatus)}
                                </td>
                                <td className={styles.tableCell}>
                                    <span className={
                                        `${styles.statusBadge} ${user.enabled ? styles.active : styles.disabled}`
                                    }>
                                        {user.enabled ? 'Active' : 'Disabled'}
                                    </span>
                                </td>
                                <td className={styles.tableCell}>
                                    {user.requiresAdminSetup && (
                                        <span className={styles.setupRequired}>
                                            Setup Required
                                        </span>
                                    )}
                                    {!user.requiresAdminSetup && user.adminTier && user.adminTier !== 'USER' && (
                                        <span className={styles.setupComplete}>
                                            ✓ Complete
                                        </span>
                                    )}
                                </td>
                                <td className={styles.tableCell}>
                                    <div className={styles.actionButtons}>
                                        <button
                                            onClick={() => toggleStatus(user)}
                                            className={
                                                `${styles.btnToggle} ${user.enabled ? styles.disable : styles.enable}`
                                            }
                                        >
                                            {user.enabled ? 'Disable' : 'Enable'}
                                        </button>
                                        {user.adminTier !== 'SUPER_ADMIN' && user.adminTier === 'USER' && (
                                            <button
                                                onClick={() => handlePromoteClick(user)}
                                                disabled={!user.twoFactorEnabled}
                                                title={!user.twoFactorEnabled ? '2FA must be enabled to promote to admin' : 'Promote user to admin'}
                                                className={`${styles.btnRole} ${styles.btnPromote} ${!user.twoFactorEnabled ? styles.btnDisabled : ''}`}
                                            >
                                                Promote
                                            </button>
                                        )}
                                        {user.adminTier === 'ADMIN' && (
                                            <button
                                                onClick={() => handleDemoteClick(user)}
                                                className={`${styles.btnRole} ${styles.btnDemote}`}
                                            >
                                                Demote
                                            </button>
                                        )}
                                        {user.adminTier === 'USER' && (
                                            <>
                                                <button
                                                    onClick={() => toggleRole(user, 'SALES')}
                                                    className={`${styles.btnToggle} ${user.roles.includes('SALES') ? styles.disable : styles.enable}`}
                                                >
                                                    {user.roles.includes('SALES') ? 'Remove SALES' : 'Add SALES'}
                                                </button>
                                                <button
                                                    onClick={() => toggleRole(user, 'SUPPORT')}
                                                    className={`${styles.btnToggle} ${user.roles.includes('SUPPORT') ? styles.disable : styles.enable}`}
                                                >
                                                    {user.roles.includes('SUPPORT') ? 'Remove SUPPORT' : 'Add SUPPORT'}
                                                </button>
                                            </>
                                        )}
                                    </div>
                                </td>
                            </tr>
                        ))}
                    </tbody>
                </table>
            </div>

            {/* Audit Logs Section */}
            {users.length > 0 && (
                <div className={styles.auditSection}>
                    <h2 className={styles.auditHeading}>User Promotions</h2>
                    <div className={styles.auditGrid}>
                        {users
                            .filter(user => user.adminTier && user.adminTier !== 'USER')
                            .map(user => (
                                <div
                                    key={user.id}
                                    className={styles.auditCard}
                                >
                                    <div
                                        className={styles.auditCardHeader}
                                        onClick={() => setExpandedUserLogs(
                                            expandedUserLogs === user.id ? null : user.id
                                        )}
                                    >
                                        <h3 className={styles.auditCardTitle}>
                                            {user.firstName} {user.lastName}
                                        </h3>
                                        <span className={styles.auditToggleIcon}>
                                            {expandedUserLogs === user.id ? '▼' : '▶'}
                                        </span>
                                    </div>

                                    {expandedUserLogs === user.id && (
                                        <AuditLogsTable userId={user.id} title="" />
                                    )}
                                </div>
                            ))
                        }
                    </div>
                    {users.filter(u => u.adminTier && u.adminTier !== 'USER').length === 0 && (
                        <p className={styles.auditEmptyState}>
                            No admin users with promotion history.
                        </p>
                    )}
                </div>
            )}

            {/* Promote User Modal */}
            {selectedUser && (
                <PromoteUserModal
                    userId={selectedUser.id}
                    userName={selectedUser.firstName && selectedUser.lastName ? `${selectedUser.firstName} ${selectedUser.lastName}` : selectedUser.email.split('@')[0] || `(account has no name)`}
                    userEmail={selectedUser.email}
                    twoFactorStatus={selectedUser.twoFactorStatus}
                    isOpen={showPromoteModal}
                    onClose={() => {
                        setShowPromoteModal(false);
                        setSelectedUser(null);
                    }}
                    onSuccess={handlePromoteSuccess}
                />
            )}

            {/* Demote User Modal */}
            {selectedUser && (
                <DemoteUserModal
                    userId={selectedUser.id}
                    userName={selectedUser.firstName && selectedUser.lastName ? `${selectedUser.firstName} ${selectedUser.lastName}` : selectedUser.email.split('@')[0] || `(account has no name)`}
                    userEmail={selectedUser.email}
                    isOpen={showDemoteModal}
                    onClose={() => {
                        setShowDemoteModal(false);
                        setSelectedUser(null);
                    }}
                    onSuccess={handleDemoteSuccess}
                />
            )}
        </div>
    );
}
