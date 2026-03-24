"use client";

import styles from "./InfoSection.module.css";

const features = [
    {
        id: 1,
        icon: "🚚",
        title: "Free Shipping",
        description: "On orders over $100. Fast delivery to your doorstep."
    },
    {
        id: 2,
        icon: "🔄",
        title: "Easy Returns",
        description: "30-day return policy. No questions asked."
    },
    {
        id: 3,
        icon: "💯",
        title: "Quality Guaranteed",
        description: "Premium products from trusted brands worldwide."
    },
    {
        id: 4,
        icon: "🔒",
        title: "Secure Checkout",
        description: "SSL encrypted. Your payment details are safe."
    }
];

export default function InfoSection() {
    return (
        <section className={styles.section}>
            <div className={styles.container}>
                <div className={styles.featureGrid}>
                    {features.map((feature) => (
                        <div key={feature.id} className={styles.featureCard}>
                            <div className={styles.iconWrapper}>
                                <span className={styles.icon}>{feature.icon}</span>
                            </div>
                            <h3>{feature.title}</h3>
                            <p>{feature.description}</p>
                        </div>
                    ))}
                </div>

                <div className={styles.newsletterSection}>
                    <div className={styles.newsletterContent}>
                        <h2>Join Our Mailing List</h2>
                        <p>Get exclusive deals, new product announcements, and adventure tips delivered to your inbox.</p>
                        <form className={styles.newsletterForm} onSubmit={(e) => {
                            e.preventDefault();
                            // Newsletter signup logic here
                        }}>
                            <input
                                type="email"
                                placeholder="Enter your email"
                                required
                                className={styles.emailInput}
                            />
                            <button type="submit" className={styles.subscribeButton}>
                                Subscribe
                            </button>
                        </form>
                    </div>
                </div>
            </div>
        </section>
    );
}
