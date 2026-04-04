"use client";

import React, { useEffect, useState } from "react";
import Link from "next/link";
import Image from "next/image";
import { useRouter } from "next/navigation";
import { getCart } from "../../services/cartService";
import CartPreview from "../CartPreview/CartPreview";
import SearchBar from "../shop/SearchBar/SearchBar";
import styles from "./Header.module.css";
import navLinks from "./navLinks";
import type { SessionVerificationDTO } from "../../services/sessionService";

interface HeaderProps {
    user: SessionVerificationDTO | null;
    loading: boolean;
    handleLogout: () => Promise<void> | (() => void);
}

export default function Header({ user, loading, handleLogout }: HeaderProps) {
    const router = useRouter();
    const [cartCount, setCartCount] = useState<number>(0);
    const [showCartPreview, setShowCartPreview] = useState(false);
    const [cartItems, setCartItems] = useState<any[]>([]);
    const [cartSubtotal, setCartSubtotal] = useState<number>(0);
    const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

    useEffect(() => {
        const fetchCartCount = async () => {
            try {
                const cart = await getCart();
                const count = cart.items?.reduce((sum: number, item: any) => sum + item.quantity, 0) || 0;
                setCartCount(count);
                setCartItems(cart.items || []);
                setCartSubtotal(cart.subtotal || 0);
            } catch {
                setCartCount(0);
                setCartItems([]);
                setCartSubtotal(0);
            }
        };

        fetchCartCount();

        const handleCartUpdate = () => fetchCartCount();
        window.addEventListener("cartUpdated", handleCartUpdate);
        return () => window.removeEventListener("cartUpdated", handleCartUpdate);
    }, [user]);

    const isAdmin = user?.roles?.includes("ROLE_ADMIN") || user?.roles?.includes("ADMIN");

    return (
        <header className={styles.header}>
            <div className={styles.upperNav}>
                <Link href="/customer-service">
                    <button className={styles.supportButton}>Support</button>
                </Link>
                <Link href="/about">
                    <button className={styles.supportButton}>About Us</button>
                </Link>
                {isAdmin && (
                    <Link href="/admin">
                        <button className={styles.adminButton}>Admin Dashboard</button>
                    </Link>
                )}
            </div>
            <div className={styles.centerNav}>
                <div className={styles.leftCenterNav}>
                    <button className={styles.homeButton}>
                        <Link href="/">
                            <Image src={'/camping-logo.svg'} alt="Campers Inc logo" width={50} height={50} />
                        </Link>
                        <Link href="/">
                            <div className={styles.homeButtonText}>Campers Inc</div>
                        </Link>
                    </button>
                </div>
                <div className={styles.middleCenterNav}>
                    <SearchBar categories={[]} />
                </div>
                <div className={styles.rightCenterNav}>
                    <button
                        className={styles.burgerButton}
                        aria-label={mobileMenuOpen ? "Close menu" : "Open menu"}
                        aria-expanded={mobileMenuOpen}
                        onClick={() => setMobileMenuOpen(!mobileMenuOpen)}
                    >
                        {mobileMenuOpen ? "✕" : "☰"}
                    </button>

                    {loading ? (
                        <span>Loading...</span>
                    ) : user ? (
                        <>
                            <Link href="/account" className={styles.accountButton}>
                                Account
                            </Link>
                            <button className={styles.loginButton} onClick={handleLogout}>
                                Logout
                            </button>
                        </>
                    ) : (
                        <div className={styles.authDiv}>
                            <Link href="/login">
                                <button className={styles.loginButton}>Sign In</button>
                            </Link>
                        </div>
                    )}

                    <div
                        className={styles.cartDiv}
                        onMouseEnter={() => setShowCartPreview(true)}
                        onMouseLeave={() => setShowCartPreview(false)}
                    >
                        <Link href="/cart">
                            <button className={styles.cartButton}>
                                <Image src={'/cart_icon.png'} alt="Cart icon" width={28} height={28} />
                                Cart
                                {cartCount > 0 && <span className={styles.cartBadge}>{cartCount}</span>}
                            </button>
                        </Link>
                        {showCartPreview && cartItems.length > 0 && (
                            <CartPreview
                                isVisible={showCartPreview}
                                items={cartItems}
                                subtotal={cartSubtotal}
                                tax={cartSubtotal * 0.1}
                                shipping={cartSubtotal > 100 ? 0 : 10}
                                total={cartSubtotal + (cartSubtotal > 100 ? 0 : 10) + cartSubtotal * 0.1}
                                itemCount={cartCount}
                                onViewCart={() => router.push("/cart")}
                                onCheckout={() => router.push("/checkout")}
                                onClearCart={async () => {
                                    try {
                                        const { clearCart } = await import("../../services/cartService");
                                        await clearCart();
                                        setShowCartPreview(false);
                                    } catch (err) {
                                        console.error("Failed to clear cart:", err);
                                    }
                                }}
                                onItemClick={(productId: number) => {
                                    setShowCartPreview(false);
                                    router.push(`/shop/product/${productId}`);
                                }}
                            />
                        )}
                    </div>
                </div>
            </div>

            {mobileMenuOpen && (
                <div className={styles.mobileMenu} role="dialog" aria-modal={true}>
                    <nav className={styles.mobileNav}>
                        {navLinks.map((link) => (
                            <Link href={link.href} key={link.href}>
                                <button className={styles.textButton} onClick={() => setMobileMenuOpen(false)}>
                                    {link.label}
                                </button>
                            </Link>
                        ))}
                        <Link href="/account">
                            <button className={styles.textButton} onClick={() => setMobileMenuOpen(false)}>
                                Account
                            </button>
                        </Link>
                        <Link href="/cart">
                            <button className={styles.textButton} onClick={() => setMobileMenuOpen(false)}>
                                Cart
                            </button>
                        </Link>
                    </nav>
                </div>
            )}

            <div className={styles.lowerNavWrapper}>
                <nav className={styles.lowerNav}>
                    {navLinks.map((link) => (
                        <Link href={link.href} key={link.href}>
                            <button className={styles.textButton}>{link.label}</button>
                        </Link>
                    ))}
                </nav>
            </div>
        </header>
    );
}
