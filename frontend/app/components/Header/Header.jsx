"use client"

import { useState, useEffect } from "react";
import Link from "next/link";
import Image from 'next/image';
import { useRouter } from "next/navigation";
import { getCart } from "../../services/cartService";
import CartPreview from "../CartPreview/CartPreview";
import SearchBar from "../shop/SearchBar/SearchBar";
import styles from "./Header.module.css"

export default function Header({
    user,
    loading,
    handleLogout,
}) {
    const router = useRouter();
    const [cartCount, setCartCount] = useState(0);
    const [showCartPreview, setShowCartPreview] = useState(false);
    const [cartItems, setCartItems] = useState([]);
    const [cartSubtotal, setCartSubtotal] = useState(0);
    const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

    // Fetch cart count on mount and when user changes
    useEffect(() => {
        const fetchCartCount = async () => {
            try {
                    const cart = await getCart();
                    const count = cart.items?.reduce((sum, item) => sum + item.quantity, 0) || 0;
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
        
        // Listen for cart updates
        const handleCartUpdate = () => fetchCartCount();
        window.addEventListener('cartUpdated', handleCartUpdate);
        
        return () => window.removeEventListener('cartUpdated', handleCartUpdate);
    }, [user]);

    // Check if user is admin
    const isAdmin = user?.roles?.includes('ROLE_ADMIN') || user?.roles?.includes('ADMIN');

    return(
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
            <div className = {styles.centerNav}>
                <div className = {styles.leftCenterNav}>
                    <button className={styles.homeButton}>
                        <Link href="/">
                        <Image src={"/camping-logo.svg"} alt="Campers Inc logo" width={50} height={50} />
                        </Link>
                        <Link href="/">
                        <div className={styles.homeButtonText}>
                            Campers Inc
                        </div>
                        </Link>
                    </button>
                </div>
                <div className = {styles.middleCenterNav}>
                    <SearchBar categories={[]} />
                </div>
                <div className = {styles.rightCenterNav}>
                    
                    {loading ? (
                        <span>Loading...</span>
                        ) : user ? (
                        <>
                            <Link href="/account" className={styles.accountButton}>Account</Link>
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
                    <div className={styles.cartDiv}
                        onMouseEnter={() => setShowCartPreview(true)}
                        onMouseLeave={() => setShowCartPreview(false)}>
                            <Link href="/cart">
                                <button className={styles.cartButton}>
                                    <Image src={"/cart_icon.png"} alt="Cart icon" width={28} height={28} />
                                    Cart
                                    {cartCount > 0 && (
                                        <span className={styles.cartBadge}>{cartCount}</span>
                                    )}
                                </button>
                            </Link>
                            {showCartPreview && cartItems.length > 0 && (
                                <CartPreview
                                    isVisible={showCartPreview}
                                    items={cartItems}
                                    subtotal={cartSubtotal}
                                    tax={cartSubtotal * 0.1}
                                    shipping={cartSubtotal > 100 ? 0 : 10}
                                    total={cartSubtotal + (cartSubtotal > 100 ? 0 : 10) + (cartSubtotal * 0.1)}
                                    itemCount={cartCount}
                                    onViewCart={() => router.push('/cart')}
                                    onCheckout={() => router.push('/checkout')}
                                    onClearCart={async () => {
                                        try {
                                            const { clearCart } = await import('../../services/cartService');
                                            await clearCart();
                                            setShowCartPreview(false);
                                        } catch (err) {
                                            console.error('Failed to clear cart:', err);
                                        }
                                    }}
                                    onItemClick={(productId) => {
                                        setShowCartPreview(false);
                                        router.push(`/shop/product/${productId}`);
                                    }}
                                />
                            )}
                    </div>
                </div>
            </div>
            <div className={styles.lowerNavWrapper}>
                <nav className = {styles.lowerNav}>
                    <Link href="/">
                        <button className={styles.textButton}>Homepage</button>
                    </Link>
                    <Link href="/shop">
                        <button className={styles.textButton}>All</button>
                    </Link>
                    <Link href="/shop/tents-shelters">
                        <button className={styles.textButton}>Tents & Shelters</button>
                    </Link>
                    <Link href="/shop/sleeping-gear">
                        <button className={styles.textButton}>Sleeping Gear</button>
                    </Link>
                    <Link href="/shop/backpacks-bags">
                        <button className={styles.textButton}>Backpacks</button>
                    </Link>
                    <Link href="/shop/outdoor-clothing">
                        <button className={styles.textButton}>Clothing</button>
                    </Link>
                    <Link href="/shop/footwear">
                        <button className={styles.textButton}>Footwear</button>
                    </Link>
                    <Link href="/shop/camp-kitchen">
                        <button className={styles.textButton}>Camp Kitchen</button>
                    </Link>
                    <Link href="/shop/gear-accessories">
                        <button className={styles.textButton}>Gear & Accessories</button>
                    </Link>
                </nav>
            </div>
        </header>
)}