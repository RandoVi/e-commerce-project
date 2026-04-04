'use client';

import MainSection from "../../components/HomePage/HomePage";
import styles from "../../../styles/pages.module.css";
import { useState } from "react";

export default function Contact() {
    const [formData, setFormData] = useState({
        name: '',
        email: '',
        subject: '',
        message: ''
    });
    const [submitted, setSubmitted] = useState(false);
    const [isSubmitting, setIsSubmitting] = useState(false);
    const [submitError, setSubmitError] = useState<string | null>(null);

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        setIsSubmitting(true);
        setSubmitError(null);
        try {
            const response = await fetch('/api/contact', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                },
                body: JSON.stringify(formData),
            });

            if (!response.ok) {
                const errorBody = await response.json().catch(() => null);
                
                // Handle rate limiting (429 status)
                if (response.status === 429) {
                    const errorMessage = errorBody?.error || 'Too many submissions. Please try again later.';
                    throw new Error(errorMessage);
                }
                
                const errorMessage = errorBody?.error || errorBody?.message || 'Failed to send message. Please try again.';
                throw new Error(errorMessage);
            }

            setSubmitted(true);
        } catch (error) {
            setSubmitError(error instanceof Error ? error.message : 'Failed to send message. Please try again.');
        } finally {
            setIsSubmitting(false);
        }
    };

    const handleChange = (e: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement | HTMLSelectElement>) => {
        setFormData(prev => ({
            ...prev,
            [e.target.name]: e.target.value
        }));
    };

    return (
        <MainSection>
            <div className={styles.heroBanner}>
                <h1>Contact Us</h1>
                <p>We&apos;re here to help with any questions about your outdoor adventures</p>
            </div>

            <div className={styles.pageContainer}>
                <div className={styles.contactGrid}>
                    <div>
                        <h2 className={styles.sectionTitle}>Send Us a Message</h2>

                        {submitted ? (
                            <div className={styles.card} style={{ textAlign: 'center', padding: '3rem' }}>
                                <svg width="60" height="60" fill="none" stroke="#2d6a2d" strokeWidth="2" viewBox="0 0 24 24" style={{ margin: '0 auto 1rem' }}>
                                    <path d="M22 11.08V12a10 10 0 11-5.93-9.14" />
                                    <path d="M22 4L12 14.01l-3-3" />
                                </svg>
                                <h3 style={{ color: '#2d6a2d', marginBottom: '0.5rem' }}>Message Sent!</h3>
                                <p style={{ color: '#6b7280' }}>
                                    Thank you for reaching out. We&apos;ll get back to you within 24-48 hours.
                                </p>
                            </div>
                        ) : (
                            <form className={styles.contactForm} onSubmit={handleSubmit}>
                                {submitError && (
                                    <div className={styles.errorAlert} role="alert">
                                        {submitError}
                                    </div>
                                )}
                                <div className={styles.formGroup}>
                                    <label htmlFor="name">Your Name</label>
                                    <input
                                        type="text"
                                        id="name"
                                        name="name"
                                        value={formData.name}
                                        onChange={handleChange}
                                        required
                                        placeholder="John Doe"
                                    />
                                </div>
                                <div className={styles.formGroup}>
                                    <label htmlFor="email">Email Address</label>
                                    <input
                                        type="email"
                                        id="email"
                                        name="email"
                                        value={formData.email}
                                        onChange={handleChange}
                                        required
                                        placeholder="john@example.com"
                                    />
                                </div>
                                <div className={styles.formGroup}>
                                    <label htmlFor="subject">Subject</label>
                                    <select
                                        id="subject"
                                        name="subject"
                                        value={formData.subject}
                                        onChange={handleChange}
                                        required
                                    >
                                        <option value="">Select a topic...</option>
                                        <option value="order">Order Inquiry</option>
                                        <option value="product">Product Question</option>
                                        <option value="return">Returns & Exchanges</option>
                                        <option value="feedback">Feedback</option>
                                        <option value="other">Other</option>
                                    </select>
                                </div>
                                <div className={styles.formGroup}>
                                    <label htmlFor="message">Message</label>
                                    <textarea
                                        id="message"
                                        name="message"
                                        value={formData.message}
                                        onChange={handleChange}
                                        required
                                        placeholder="How can we help you?"
                                    />
                                </div>
                                <button type="submit" className={styles.submitButton} disabled={isSubmitting}>
                                    {isSubmitting ? 'Sending...' : 'Send Message'}
                                </button>
                            </form>
                        )}
                    </div>

                    <div className={styles.contactInfo}>
                        <h3>Get In Touch</h3>

                        <div className={styles.contactItem}>
                            <div className={styles.contactItemIcon}>
                                <svg width="20" height="20" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                                    <path d="M4 4h16c1.1 0 2 .9 2 2v12c0 1.1-.9 2-2 2H4c-1.1 0-2-.9-2-2V6c0-1.1.9-2 2-2z" />
                                    <path d="M22 6l-10 7L2 6" />
                                </svg>
                            </div>
                            <div className={styles.contactItemText}>
                                <h4>Email</h4>
                                <a href="mailto:support@trailblaze.com">support@trailblaze.com</a>
                            </div>
                        </div>

                        <div className={styles.contactItem}>
                            <div className={styles.contactItemIcon}>
                                <svg width="20" height="20" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                                    <path d="M22 16.92v3a2 2 0 01-2.18 2 19.79 19.79 0 01-8.63-3.07 19.5 19.5 0 01-6-6 19.79 19.79 0 01-3.07-8.67A2 2 0 014.11 2h3a2 2 0 012 1.72 12.84 12.84 0 00.7 2.81 2 2 0 01-.45 2.11L8.09 9.91a16 16 0 006 6l1.27-1.27a2 2 0 012.11-.45 12.84 12.84 0 002.81.7A2 2 0 0122 16.92z" />
                                </svg>
                            </div>
                            <div className={styles.contactItemText}>
                                <h4>Phone</h4>
                                <a href="tel:+18005551234">1-800-555-1234</a>
                                <p>Mon-Fri: 8AM - 8PM EST</p>
                            </div>
                        </div>

                        <div className={styles.contactItem}>
                            <div className={styles.contactItemIcon}>
                                <svg width="20" height="20" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                                    <path d="M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0118 0z" />
                                    <circle cx="12" cy="10" r="3" />
                                </svg>
                            </div>
                            <div className={styles.contactItemText}>
                                <h4>Address</h4>
                                <p>123 Adventure Lane<br />Boulder, CO 80301</p>
                            </div>
                        </div>

                        <div className={styles.contactItem}>
                            <div className={styles.contactItemIcon}>
                                <svg width="20" height="20" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                                    <circle cx="12" cy="12" r="10" />
                                    <path d="M12 6v6l4 2" />
                                </svg>
                            </div>
                            <div className={styles.contactItemText}>
                                <h4>Business Hours</h4>
                                <p>Monday - Friday: 8AM - 8PM<br />Saturday: 9AM - 6PM<br />Sunday: 10AM - 4PM</p>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </MainSection>
    );
}