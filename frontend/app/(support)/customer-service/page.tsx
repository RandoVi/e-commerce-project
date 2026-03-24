'use client';

import styles from "../../../styles/pages.module.css";
import Link from "next/link";
import { useState } from "react";

const faqs = [
    {
        question: "What is your return policy?",
        answer: "We offer a 60-day return policy on all unused items in original packaging. Outdoor gear that has been used on trails can be returned within 30 days if it doesn't meet your expectations - we want you to be completely satisfied with your purchase."
    },
    {
        question: "How long does shipping take?",
        answer: "Standard shipping takes 5-7 business days. Expedited shipping (2-3 business days) and overnight shipping are also available at checkout. Orders over $75 qualify for free standard shipping."
    },
    {
        question: "Do you ship internationally?",
        answer: "Yes! We ship to over 50 countries. International shipping rates and delivery times vary by location. You can see the exact cost and estimated delivery time at checkout."
    },
    {
        question: "How do I track my order?",
        answer: "Once your order ships, you'll receive an email with a tracking number. You can also track your order by logging into your account and viewing your order history."
    },
    {
        question: "What payment methods do you accept?",
        answer: "We accept all major credit cards (Visa, Mastercard, American Express, Discover), PayPal, Apple Pay, and Google Pay. We also offer financing options through Affirm for orders over $150."
    },
    {
        question: "Do you offer price matching?",
        answer: "Yes! If you find an identical item at a lower price from an authorized retailer within 14 days of purchase, we'll match that price. Contact our support team with proof of the lower price."
    }
];

export default function CustomerServicePage() {
    const [openFaq, setOpenFaq] = useState<number | null>(0);

    return (
        <>
            <div className={styles.heroBanner}>
                <h1>Support Center</h1>
                <p>We&apos;re here to help you gear up for your next adventure</p>
            </div>

            <div className={styles.pageContainer}>
                <section className={styles.section}>
                    <h2 className={styles.sectionTitle}>How Can We Help?</h2>
                    <div className={styles.cardsGrid}>
                        <div className={styles.card}>
                            <div className={styles.cardIcon}>
                                <svg width="28" height="28" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                                    <rect x="1" y="3" width="15" height="13" />
                                    <path d="M16 8h4l3 3v5h-7V8z" />
                                    <circle cx="5.5" cy="18.5" r="2.5" />
                                    <circle cx="18.5" cy="18.5" r="2.5" />
                                </svg>
                            </div>
                            <h3 className={styles.cardTitle}>Track Your Order</h3>
                            <p className={styles.cardText}>
                                Check the status of your order and get real-time shipping updates.
                            </p>
                            <Link href="/account" style={{ color: '#d97706', fontWeight: 600, textDecoration: 'none', marginTop: '1rem', display: 'inline-block' }}>
                                Track Order →
                            </Link>
                        </div>
                        <div className={styles.card}>
                            <div className={styles.cardIcon}>
                                <svg width="28" height="28" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                                    <path d="M16 21v-2a4 4 0 00-4-4H5a4 4 0 00-4 4v2" />
                                    <circle cx="8.5" cy="7" r="4" />
                                    <path d="M20 8v6M23 11h-6" />
                                </svg>
                            </div>
                            <h3 className={styles.cardTitle}>Returns & Exchanges</h3>
                            <p className={styles.cardText}>
                                Not satisfied? Start a return or exchange with our hassle-free process.
                            </p>
                            <Link href="/contact" style={{ color: '#d97706', fontWeight: 600, textDecoration: 'none', marginTop: '1rem', display: 'inline-block' }}>
                                Start Return →
                            </Link>
                        </div>
                        <div className={styles.card}>
                            <div className={styles.cardIcon}>
                                <svg width="28" height="28" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                                    <path d="M21 15a2 2 0 01-2 2H7l-4 4V5a2 2 0 012-2h14a2 2 0 012 2z" />
                                </svg>
                            </div>
                            <h3 className={styles.cardTitle}>Contact Support</h3>
                            <p className={styles.cardText}>
                                Have a question? Our friendly team is ready to help you out.
                            </p>
                            <Link href="/contact" style={{ color: '#d97706', fontWeight: 600, textDecoration: 'none', marginTop: '1rem', display: 'inline-block' }}>
                                Get Help →
                            </Link>
                        </div>
                    </div>
                </section>

                <section className={styles.section}>
                    <h2 className={styles.sectionTitle}>Frequently Asked Questions</h2>
                    <div className={styles.faqList}>
                        {faqs.map((faq, index) => (
                            <div key={index} className={styles.faqItem}>
                                <div
                                    className={styles.faqQuestion}
                                    onClick={() => setOpenFaq(openFaq === index ? null : index)}
                                    style={{ cursor: 'pointer' }}
                                >
                                    <span>{faq.question}</span>
                                    <svg
                                        width="20"
                                        height="20"
                                        fill="none"
                                        stroke="currentColor"
                                        strokeWidth="2"
                                        viewBox="0 0 24 24"
                                        style={{
                                            transform: openFaq === index ? 'rotate(180deg)' : 'rotate(0deg)',
                                            transition: 'transform 0.2s ease'
                                        }}
                                    >
                                        <path d="M6 9l6 6 6-6" />
                                    </svg>
                                </div>
                                {openFaq === index && (
                                    <div className={styles.faqAnswer}>
                                        {faq.answer}
                                    </div>
                                )}
                            </div>
                        ))}
                    </div>
                </section>

                <section className={styles.section}>
                    <h2 className={styles.sectionTitle}>Contact Us Directly</h2>
                    <div className={styles.cardsGrid} style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))' }}>
                        <div className={styles.card} style={{ textAlign: 'center' }}>
                            <svg width="40" height="40" fill="none" stroke="#2d6a2d" strokeWidth="2" viewBox="0 0 24 24" style={{ margin: '0 auto 1rem' }}>
                                <path d="M22 16.92v3a2 2 0 01-2.18 2 19.79 19.79 0 01-8.63-3.07 19.5 19.5 0 01-6-6 19.79 19.79 0 01-3.07-8.67A2 2 0 014.11 2h3a2 2 0 012 1.72 12.84 12.84 0 00.7 2.81 2 2 0 01-.45 2.11L8.09 9.91a16 16 0 006 6l1.27-1.27a2 2 0 012.11-.45 12.84 12.84 0 002.81.7A2 2 0 0122 16.92z" />
                            </svg>
                            <h4 style={{ marginBottom: '0.5rem' }}>Call Us</h4>
                            <p style={{ color: '#6b7280' }}>1-800-555-1234</p>
                            <p style={{ color: '#9ca3af', fontSize: '0.85rem' }}>Mon-Fri: 8AM-8PM EST</p>
                        </div>
                        <div className={styles.card} style={{ textAlign: 'center' }}>
                            <svg width="40" height="40" fill="none" stroke="#2d6a2d" strokeWidth="2" viewBox="0 0 24 24" style={{ margin: '0 auto 1rem' }}>
                                <path d="M4 4h16c1.1 0 2 .9 2 2v12c0 1.1-.9 2-2 2H4c-1.1 0-2-.9-2-2V6c0-1.1.9-2 2-2z" />
                                <path d="M22 6l-10 7L2 6" />
                            </svg>
                            <h4 style={{ marginBottom: '0.5rem' }}>Email Us</h4>
                            <p style={{ color: '#6b7280' }}>support@trailblaze.com</p>
                            <p style={{ color: '#9ca3af', fontSize: '0.85rem' }}>Response within 24 hours</p>
                        </div>
                    </div>
                </section>
            </div>
        </>
    );
}