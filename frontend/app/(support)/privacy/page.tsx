import styles from "../../../styles/pages.module.css";

export default function PrivacyPage() {
    return (
        <main>
            <div className={styles.heroBanner}>
                <h1>Privacy Policy</h1>
                <p>Your privacy is important to us</p>
            </div>

            <div className={styles.pageContainerNarrow}>
                <div className={styles.legalContent}>
                    <p className={styles.lastUpdated}>Last updated: February 1, 2026</p>

                    <h2>1. Information We Collect</h2>
                    <p>
                        At TrailBlaze Outfitters, we collect information you provide directly to us, such as when you 
                        create an account, make a purchase, subscribe to our newsletter, or contact us for support.
                    </p>
                    <p>This information may include:</p>
                    <ul>
                        <li>Name, email address, and phone number</li>
                        <li>Billing and shipping addresses</li>
                        <li>Payment information (processed securely through our payment providers)</li>
                        <li>Order history and preferences</li>
                        <li>Communications you send to us</li>
                    </ul>

                    <h2>2. How We Use Your Information</h2>
                    <p>We use the information we collect to:</p>
                    <ul>
                        <li>Process and fulfill your orders</li>
                        <li>Send you order confirmations and shipping updates</li>
                        <li>Respond to your questions and provide customer support</li>
                        <li>Send promotional communications (with your consent)</li>
                        <li>Improve our website, products, and services</li>
                        <li>Detect and prevent fraud</li>
                    </ul>

                    <h2>3. Information Sharing</h2>
                    <p>
                        We do not sell, trade, or rent your personal information to third parties. We may share your 
                        information only in the following circumstances:
                    </p>
                    <ul>
                        <li>With service providers who assist in our operations (shipping, payment processing)</li>
                        <li>To comply with legal obligations</li>
                        <li>To protect our rights and prevent fraud</li>
                        <li>With your consent</li>
                    </ul>

                    <h2>4. Data Security</h2>
                    <p>
                        We implement appropriate technical and organizational measures to protect your personal 
                        information against unauthorized access, alteration, disclosure, or destruction. All payment 
                        transactions are encrypted using SSL technology.
                    </p>

                    <h2>5. Cookies and Tracking</h2>
                    <p>
                        We use cookies and similar technologies to enhance your browsing experience, analyze site 
                        traffic, and personalize content. You can control cookie preferences through your browser settings.
                    </p>

                    <h2>6. Your Rights</h2>
                    <p>You have the right to:</p>
                    <ul>
                        <li>Access the personal information we hold about you</li>
                        <li>Request correction of inaccurate information</li>
                        <li>Request deletion of your personal information</li>
                        <li>Opt-out of marketing communications</li>
                        <li>Withdraw consent where applicable</li>
                    </ul>

                    <h2>7. Children&apos;s Privacy</h2>
                    <p>
                        Our services are not directed to individuals under 16 years of age. We do not knowingly 
                        collect personal information from children.
                    </p>

                    <h2>8. Changes to This Policy</h2>
                    <p>
                        We may update this Privacy Policy from time to time. We will notify you of any changes by 
                        posting the new policy on this page and updating the &quot;Last updated&quot; date.
                    </p>

                    <h2>9. Contact Us</h2>
                    <p>
                        If you have any questions about this Privacy Policy, please contact us at:
                    </p>
                    <ul>
                        <li>Email: privacy@trailblaze.com</li>
                        <li>Phone: 1-800-555-1234</li>
                        <li>Address: 123 Adventure Lane, Boulder, CO 80301</li>
                    </ul>
                </div>
            </div>
        </main>
    );
}