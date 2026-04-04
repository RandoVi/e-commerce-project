"use client";

import React, { useState, useEffect, useRef } from "react";
import Link from "next/link";
import Image from "next/image";
import styles from "./HeaderResponsive.module.css";
import navLinks from "./navLinks";
import { getCart } from "../../services/cartService";
import type { SessionVerificationDTO } from "../../services/sessionService";

type HeaderResponsiveProps = {
    user: SessionVerificationDTO | null;
    loading: boolean;
    onLogout: () => Promise<void> | (() => void);
};

export default function HeaderResponsive({ user, loading, onLogout }: HeaderResponsiveProps) {
    const [open, setOpen] = useState(false);
    const [cartCount, setCartCount] = useState<number>(0);
    const menuId = "mobile-primary";
    const mobileRef = useRef<HTMLDivElement | null>(null);

    useEffect(() => {
        function onKey(e: KeyboardEvent) {
            if (e.key === "Escape") setOpen(false);
        }
        if (open) window.addEventListener("keydown", onKey);
        return () => window.removeEventListener("keydown", onKey);
    }, [open]);

    // Fetch cart count and session info
    useEffect(() => {
        let mounted = true;

        async function load() {
            try {
                const cart = await getCart();
                if (!mounted) return;
                const count = cart.items?.reduce((s, i) => s + (i.quantity || 0), 0) || 0;
                setCartCount(count);
            } catch (err) {
                if (!mounted) return;
                setCartCount(0);
            }
        }

        load();

        const handler = () => {
            // re-fetch cart on cartUpdated events
            getCart().then(c => {
                const count = c.items?.reduce((s, i) => s + (i.quantity || 0), 0) || 0;
                setCartCount(count);
            }).catch(() => { });
        };

        window.addEventListener('cartUpdated', handler as EventListener);
        return () => { mounted = false; window.removeEventListener('cartUpdated', handler as EventListener); };
    }, []);

    const handleLogoutClick = async () => {
        try {
            await Promise.resolve(onLogout());
        } catch (err) {
            console.error('Logout failed', err);
        }
        setOpen(false);
    };

    const isAdmin = user?.roles?.includes("ROLE_ADMIN") || user?.roles?.includes("ADMIN");

    return (
        <header className={styles.header} role="banner">
            <div className={styles.inner}>
                <div className={styles.brand}>
                    <Link href="/" className={styles.logoLink} aria-label="Campers Inc home">
                        <Image src="/camping-logo.svg" alt="Campers Inc logo" width={40} height={40} />
                        <span className={styles.siteTitle}>Campers Inc</span>
                    </Link>
                </div>

                <nav className={styles.desktopNav} aria-label="Primary">
                    {navLinks.map((l) => (
                        <Link href={l.href} key={l.href} className={styles.navLink}>
                            {l.label}
                        </Link>
                    ))}
                </nav>

                <div className={styles.controls}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                        <Link href="/cart" className={styles.cart} aria-label="View cart">
                            <Image src="/cart_icon.png" alt="Shopping cart" width={24} height={24} />
                            {cartCount > 0 && (
                                <span aria-live="polite" style={{ marginLeft: 6 }} className={styles.cartBadge}>{cartCount}</span>
                            )}
                        </Link>

                        {loading ? (
                            <span style={{ fontSize: '0.9rem' }}>Loading…</span>
                        ) : user ? (
                            <>
                                <Link href="/account" className={styles.navLink}>
                                    Account
                                </Link>
                                {isAdmin && (
                                    <Link href="/admin" className={styles.navLink}>
                                        Admin Dashboard
                                    </Link>
                                )}
                                <button
                                    onClick={handleLogoutClick}
                                    className={styles.navLink}
                                    style={{ background: 'transparent', border: 'none', cursor: 'pointer' }}
                                >
                                    Logout
                                </button>
                            </>
                        ) : (
                            <Link href="/login" className={styles.navLink}>
                                Sign In
                            </Link>
                        )}
                    </div>

                    <button
                        className={styles.burger}
                        aria-expanded={open}
                        aria-controls={menuId}
                        aria-label={open ? "Close menu" : "Open menu"}
                        onClick={() => setOpen((s) => !s)}
                    >
                        <span className={styles.burgerIcon} aria-hidden>
                            {open ? "✕" : "☰"}
                        </span>
                    </button>
                </div>
            </div>

            <div id={menuId} ref={mobileRef} className={`${styles.mobileMenu} ${open ? styles.open : ""}`} role="dialog" aria-modal="true">
                <nav className={styles.mobileNav} aria-label="Mobile primary">
                    {navLinks.map((l) => (
                        <Link href={l.href} key={l.href} className={styles.mobileNavLink} onClick={() => setOpen(false)}>
                            {l.label}
                        </Link>
                    ))}
                    <Link href="/cart" className={styles.mobileNavLink} onClick={() => setOpen(false)}>
                        Cart{cartCount > 0 ? ` (${cartCount})` : ''}
                    </Link>
                    {loading ? (
                        <span className={styles.mobileNavLink}>Loading…</span>
                    ) : user ? (
                        <>
                            <Link href="/account" className={styles.mobileNavLink} onClick={() => setOpen(false)}>
                                Account
                            </Link>
                            {isAdmin && (
                                <Link href="/admin" className={styles.mobileNavLink} onClick={() => setOpen(false)}>
                                    Admin Dashboard
                                </Link>
                            )}
                            <button type="button" className={styles.mobileNavLink} onClick={handleLogoutClick}>
                                Logout
                            </button>
                        </>
                    ) : (
                        <Link href="/login" className={styles.mobileNavLink} onClick={() => setOpen(false)}>
                            Sign In
                        </Link>
                    )}
                </nav>
            </div>
        </header>
    );
}
