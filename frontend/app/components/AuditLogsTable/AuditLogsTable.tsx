"use client";

import { useState, useEffect, useCallback } from "react";
import { getAuditLogs } from "../../services/authService";
import styles from "../../../styles/pages.module.css";

interface AuditLog {
    id: number;
    performedByUserId: number;
    performedByEmail: string;
    targetUserId: number;
    targetUserEmail: string;
    action: string;
    details: string;
    timestamp: string;
    ipAddress: string;
}

interface AuditLogsTableProps {
    userId: number;
    title?: string;
}

export default function AuditLogsTable({ userId, title = "Audit Logs" }: AuditLogsTableProps) {
    const [logs, setLogs] = useState<AuditLog[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);

    const loadAuditLogs = useCallback(async () => {
        setLoading(true);
        setError(null);
        try {
            const data = await getAuditLogs(userId);
            setLogs(Array.isArray(data) ? data : []);
        } catch (err) {
            setError(err instanceof Error ? err.message : "Failed to load audit logs");
            setLogs([]);
        } finally {
            setLoading(false);
        }
    }, [userId]);

    useEffect(() => {
        loadAuditLogs();
    }, [loadAuditLogs]);

    const formatDate = (timestamp: string) => {
        return new Date(timestamp).toLocaleString();
    };

    const getActionBadgeColor = (action: string): string => {
        switch (action.toUpperCase()) {
            case "PROMOTED_TO_ADMIN":
                return "#28a745";
            case "DEMOTED_FROM_ADMIN":
                return "#ffc107";
            case "ADMIN_2FA_SETUP":
                return "#17a2b8";
            case "ADMIN_PASSWORD_RESET":
                return "#007bff";
            default:
                return "#6c757d";
        }
    };

    if (loading) {
        return <div className={styles.loadingContainer}>Loading audit logs...</div>;
    }

    if (error) {
        return (
            <div className={styles.errorContainer} role="alert">
                <p>{error}</p>
                <button onClick={loadAuditLogs} className={styles.secondaryButton}>
                    Retry
                </button>
            </div>
        );
    }

    if (logs.length === 0) {
        return (
            <div className={styles.container}>
                <h2>{title}</h2>
                <p className={styles.emptyState}>No audit logs found for this user.</p>
            </div>
        );
    }

    return (
        <div className={styles.container}>
            <h2>{title}</h2>

            <div className={styles.tableWrapper} style={{ overflowX: "auto" }}>
                <table className={styles.table}>
                    <thead>
                        <tr>
                            <th>Date & Time</th>
                            <th>Action</th>
                            <th>Performed By</th>
                            <th>Details</th>
                            <th>IP Address</th>
                        </tr>
                    </thead>
                    <tbody>
                        {logs.map((log) => (
                            <tr key={log.id}>
                                <td>{formatDate(log.timestamp)}</td>
                                <td>
                                    <span
                                        style={{
                                            display: "inline-block",
                                            backgroundColor: getActionBadgeColor(log.action),
                                            color: "white",
                                            padding: "0.25rem 0.75rem",
                                            borderRadius: "4px",
                                            fontSize: "0.9rem",
                                            fontWeight: "500",
                                        }}
                                    >
                                        {log.action}
                                    </span>
                                </td>
                                <td>
                                    <div style={{ fontSize: "0.9rem" }}>
                                        <div>{log.performedByEmail}</div>
                                        <div style={{ color: "#666", fontSize: "0.85rem" }}>
                                            (ID: {log.performedByUserId})
                                        </div>
                                    </div>
                                </td>
                                <td style={{ maxWidth: "400px", wordBreak: "break-word" }}>
                                    {log.details || "—"}
                                </td>
                                <td style={{ fontSize: "0.9rem", whiteSpace: "nowrap" }}>
                                    {log.ipAddress || "—"}
                                </td>
                            </tr>
                        ))}
                    </tbody>
                </table>
            </div>
        </div>
    );
}
