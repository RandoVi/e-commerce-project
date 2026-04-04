"use client";

import { useEffect, useState } from "react";
import { usePathname, useRouter } from "next/navigation";
import { checkSession, type SessionVerificationDTO } from "../../services/sessionService";

function isAdminUser(session: SessionVerificationDTO | null) {
    return Boolean(session?.roles?.some(role => role === "ADMIN" || role === "SUPER_ADMIN"));
}

export default function AdminLayout({ children }: { children: React.ReactNode }) {
    const router = useRouter();
    const pathname = usePathname();
    const [session, setSession] = useState<SessionVerificationDTO | null>(null);
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        let cancelled = false;

        const verify = async () => {
            setLoading(true);
            const currentSession = await checkSession();

            if (cancelled) return;

            setSession(currentSession);
            const adminAllowed = isAdminUser(currentSession);

            if (!currentSession) {
                router.replace(`/login?redirect=${encodeURIComponent(pathname)}`);
                return;
            }

            if (!adminAllowed) {
                router.replace("/");
                return;
            }

            setLoading(false);
        };

        verify();

        return () => {
            cancelled = true;
        };
    }, [pathname, router]);

    if (loading || !isAdminUser(session)) {
        return (
            <div style={{ minHeight: "60vh", display: "flex", alignItems: "center", justifyContent: "center" }}>
                <p>Checking admin access...</p>
            </div>
        );
    }

    return <>{children}</>;
}