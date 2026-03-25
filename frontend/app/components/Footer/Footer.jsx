"use client"
import Link from "next/link";
import Image from 'next/image';
import styles from "./Footer.module.css"

export default function Footer() {
    return (
        <footer className={styles.footer}>
            {/* Main Footer Content */}
            <div className={styles.footerMain}>
                {/* Brand Section */}
                <div className={styles.footerBrand}>
                    <div className={styles.logoContainer}>
                        <Image src="/camping-logo.svg" alt="Campers Inc" width={48} height={48} />
                        <span className={styles.brandName}>Campers Inc</span>
                    </div>
                    <p className={styles.brandDescription}>
                        Your trusted partner for outdoor adventures since 4000BC.
                        Quality gear for every trail, summit, and campsite.
                    </p>
                    <div className={styles.socialLinks}>
                        <a href="https://facebook.com/" className={styles.socialLink} target="_blank" rel="noopener noreferrer" aria-label="Facebook">
                            <svg width="20" height="20" fill="currentColor" viewBox="0 0 24 24">
                                <path d="M24 12.073c0-6.627-5.373-12-12-12s-12 5.373-12 12c0 5.99 4.388 10.954 10.125 11.854v-8.385H7.078v-3.47h3.047V9.43c0-3.007 1.792-4.669 4.533-4.669 1.312 0 2.686.235 2.686.235v2.953H15.83c-1.491 0-1.956.925-1.956 1.874v2.25h3.328l-.532 3.47h-2.796v8.385C19.612 23.027 24 18.062 24 12.073z"/>
                            </svg>
                        </a>
                        <a href="https://instagram.com/" className={styles.socialLink} target="_blank" rel="noopener noreferrer" aria-label="Instagram">
                            <svg width="20" height="20" fill="currentColor" viewBox="0 0 24 24">
                                <path d="M12 2.163c3.204 0 3.584.012 4.85.07 3.252.148 4.771 1.691 4.919 4.919.058 1.265.069 1.645.069 4.849 0 3.205-.012 3.584-.069 4.849-.149 3.225-1.664 4.771-4.919 4.919-1.266.058-1.644.07-4.85.07-3.204 0-3.584-.012-4.849-.07-3.26-.149-4.771-1.699-4.919-4.92-.058-1.265-.07-1.644-.07-4.849 0-3.204.013-3.583.07-4.849.149-3.227 1.664-4.771 4.919-4.919 1.266-.057 1.645-.069 4.849-.069zM12 0C8.741 0 8.333.014 7.053.072 2.695.272.273 2.69.073 7.052.014 8.333 0 8.741 0 12c0 3.259.014 3.668.072 4.948.2 4.358 2.618 6.78 6.98 6.98C8.333 23.986 8.741 24 12 24c3.259 0 3.668-.014 4.948-.072 4.354-.2 6.782-2.618 6.979-6.98.059-1.28.073-1.689.073-4.948 0-3.259-.014-3.667-.072-4.947-.196-4.354-2.617-6.78-6.979-6.98C15.668.014 15.259 0 12 0zm0 5.838a6.162 6.162 0 100 12.324 6.162 6.162 0 000-12.324zM12 16a4 4 0 110-8 4 4 0 010 8zm6.406-11.845a1.44 1.44 0 100 2.881 1.44 1.44 0 000-2.881z"/>
                            </svg>
                        </a>
                        <a href="https://twitter.com/" className={styles.socialLink} target="_blank" rel="noopener noreferrer" aria-label="X (Twitter)">
                            <svg width="20" height="20" fill="currentColor" viewBox="0 0 24 24">
                                <path d="M18.244 2.25h3.308l-7.227 8.26 8.502 11.24H16.17l-5.214-6.817L4.99 21.75H1.68l7.73-8.835L1.254 2.25H8.08l4.713 6.231zm-1.161 17.52h1.833L7.084 4.126H5.117z"/>
                            </svg>
                        </a>
                        <a href="https://youtube.com/" className={styles.socialLink} target="_blank" rel="noopener noreferrer" aria-label="YouTube">
                            <svg width="20" height="20" fill="currentColor" viewBox="0 0 24 24">
                                <path d="M23.498 6.186a3.016 3.016 0 0 0-2.122-2.136C19.505 3.545 12 3.545 12 3.545s-7.505 0-9.377.505A3.017 3.017 0 0 0 .502 6.186C0 8.07 0 12 0 12s0 3.93.502 5.814a3.016 3.016 0 0 0 2.122 2.136c1.871.505 9.376.505 9.376.505s7.505 0 9.377-.505a3.015 3.015 0 0 0 2.122-2.136C24 15.93 24 12 24 12s0-3.93-.502-5.814zM9.545 15.568V8.432L15.818 12l-6.273 3.568z"/>
                            </svg>
                        </a>
                    </div>
                </div>

                {/* Shop Links */}
                <div className={styles.footerSection}>
                    <h4>Shop</h4>
                    <ul>
                        <li><Link href="/shop">All Products</Link></li>
                        <li><Link href="/shop/tents-shelters">Tents & Shelters</Link></li>
                        <li><Link href="/shop/sleeping-gear">Sleeping Gear</Link></li>
                        <li><Link href="/shop/backpacks-bags">Backpacks & Bags</Link></li>
                        <li><Link href="/shop/outdoor-clothing">Outdoor Clothing</Link></li>
                        <li><Link href="/shop/footwear">Footwear</Link></li>
                    </ul>
                </div>

                {/* Support Links */}
                <div className={styles.footerSection}>
                    <h4>Support</h4>
                    <ul>
                        <li><Link href="/customer-service">Support Center</Link></li>
                        <li><Link href="/contact">Contact Us</Link></li>
                        <li><Link href="/about">About Us</Link></li>
                        <li><Link href="/tips">Outdoor Tips</Link></li>
                    </ul>
                </div>

                {/* Contact Info */}
                <div className={styles.footerSection}>
                    <h4>Contact</h4>
                    <ul className={styles.contactList}>
                        <li>
                            <svg width="16" height="16" fill="currentColor" viewBox="0 0 24 24">
                                <path d="M20 4H4c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2zm0 4l-8 5-8-5V6l8 5 8-5v2z"/>
                            </svg>
                            <a href="mailto:support@campersinc.com">support@campersinc.com</a>
                        </li>
                        <li>
                            <svg width="16" height="16" fill="currentColor" viewBox="0 0 24 24">
                                <path d="M6.62 10.79c1.44 2.83 3.76 5.14 6.59 6.59l2.2-2.2c.27-.27.67-.36 1.02-.24 1.12.37 2.33.57 3.57.57.55 0 1 .45 1 1V20c0 .55-.45 1-1 1-9.39 0-17-7.61-17-17 0-.55.45-1 1-1h3.5c.55 0 1 .45 1 1 0 1.25.2 2.45.57 3.57.11.35.03.74-.25 1.02l-2.2 2.2z"/>
                            </svg>
                            <a href="tel:+18005551234">1-800-555-1234</a>
                        </li>
                        <li>
                            <svg width="16" height="16" fill="currentColor" viewBox="0 0 24 24">
                                <path d="M12 2C8.13 2 5 5.13 5 9c0 5.25 7 13 7 13s7-7.75 7-13c0-3.87-3.13-7-7-7zm0 9.5c-1.38 0-2.5-1.12-2.5-2.5s1.12-2.5 2.5-2.5 2.5 1.12 2.5 2.5-1.12 2.5-2.5 2.5z"/>
                            </svg>
                            <span>123 Adventure Lane<br/>Portland, OR 97201</span>
                        </li>
                    </ul>
                </div>
            </div>

            {/* Footer Bottom */}
            <div className={styles.footerBottom}>
                <div className={styles.footerBottomContent}>
                    <p className={styles.copyright}>
                        &copy; {new Date().getFullYear()} Campers Inc. All rights reserved.
                    </p>
                    <div className={styles.legalLinks}>
                        <Link href="/privacy">Privacy Policy</Link>
                        <Link href="/terms">Terms of Service</Link>
                    </div>
                    <div className={styles.paymentMethods}>
                        <span>We accept:</span>
                        <div className={styles.paymentIcons}>
                            {/* Visa */}
                            <svg width="38" height="24" viewBox="0 0 38 24" fill="none">
                                <rect width="38" height="24" rx="4" fill="#fff"/>
                                <path d="M15.5 16.5h-2.2l1.4-8.5h2.2l-1.4 8.5zm7.8-8.3c-.4-.2-1.1-.4-2-.4-2.2 0-3.7 1.1-3.7 2.7 0 1.2 1.1 1.8 1.9 2.2.8.4 1.1.7 1.1 1 0 .6-.7.8-1.3.8-.9 0-1.3-.1-2-.4l-.3-.1-.3 1.8c.5.2 1.4.4 2.4.4 2.3 0 3.8-1.1 3.9-2.8 0-.9-.6-1.6-1.8-2.2-.8-.4-1.2-.6-1.2-1 0-.3.4-.7 1.2-.7.7 0 1.2.1 1.6.3l.2.1.3-1.7zm5.6-.2h-1.7c-.5 0-.9.1-1.2.6l-3.3 7.9h2.3l.5-1.3h2.9c.1.3.3 1.3.3 1.3h2l-1.8-8.5zm-2.8 5.5l.9-2.5.3-.8.1.4.5 2.9h-1.8zM10.8 8l-2.1 5.8-.2-1.2-.8-3.8c-.1-.5-.5-.7-1-.8H3l-.1.3c.8.2 1.5.5 2.1.8l1.9 7.4h2.4l3.6-8.5h-2.1z" fill="#1A1F71"/>
                            </svg>
                            {/* Mastercard */}
                            <svg width="38" height="24" viewBox="0 0 38 24" fill="none">
                                <rect width="38" height="24" rx="4" fill="#fff"/>
                                <circle cx="15" cy="12" r="7" fill="#EB001B"/>
                                <circle cx="23" cy="12" r="7" fill="#F79E1B"/>
                                <path d="M19 6.5a7 7 0 010 11 7 7 0 000-11z" fill="#FF5F00"/>
                            </svg>
                            {/* PayPal */}
                            <svg width="38" height="24" viewBox="0 0 38 24" fill="none">
                                <rect width="38" height="24" rx="4" fill="#fff"/>
                                <path d="M14.5 7h3.2c1.7 0 2.9.7 2.6 2.5-.3 2.3-1.7 3.5-3.8 3.5h-.9c-.3 0-.5.2-.6.5l-.5 3h-2.1l1.5-9c.1-.3.3-.5.6-.5z" fill="#003087"/>
                                <path d="M23.5 7h3.2c1.7 0 2.9.7 2.6 2.5-.3 2.3-1.7 3.5-3.8 3.5h-.9c-.3 0-.5.2-.6.5l-.5 3h-2.1l1.5-9c.1-.3.3-.5.6-.5z" fill="#0070E0"/>
                            </svg>
                        </div>
                    </div>
                </div>
            </div>
        </footer>
    )
}