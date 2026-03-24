import styles from "../../../styles/pages.module.css";

export default function TermsPage() {
    return (
        <main>
            <div className={styles.heroBanner}>
                <h1>Terms of Service</h1>
                <p>Please read these terms carefully before using our services</p>
            </div>

            <div className={styles.pageContainerNarrow}>
                <div className={styles.legalContent}>
                    <p className={styles.lastUpdated}>Last updated: February 1, 2026</p>

                    <h2>1. Acceptance of Terms</h2>
                    <p>
                        By accessing or using the TrailBlaze Outfitters website and services, you agree to be bound 
                        by these Terms of Service. If you do not agree to these terms, please do not use our services.
                    </p>

                    <h2>2. Use of Our Services</h2>
                    <p>
                        You agree to use our services only for lawful purposes and in accordance with these terms. 
                        You are responsible for maintaining the confidentiality of your account credentials.
                    </p>
                    <p>You agree not to:</p>
                    <ul>
                        <li>Use our services for any illegal or unauthorized purpose</li>
                        <li>Attempt to gain unauthorized access to our systems</li>
                        <li>Interfere with or disrupt our services</li>
                        <li>Submit false or misleading information</li>
                        <li>Violate any applicable laws or regulations</li>
                    </ul>

                    <h2>3. Products and Orders</h2>
                    <p>
                        All products are subject to availability. We reserve the right to limit quantities, refuse 
                        orders, or cancel orders at our discretion. Prices are subject to change without notice.
                    </p>
                    <p>
                        Product images are for illustration purposes only. Actual products may vary slightly in 
                        color or appearance.
                    </p>

                    <h2>4. Payment Terms</h2>
                    <p>
                        Payment is due at the time of order. We accept major credit cards and other payment methods 
                        as displayed during checkout. All payments are processed securely through our payment providers.
                    </p>

                    <h2>5. Shipping and Delivery</h2>
                    <p>
                        Shipping times are estimates and not guaranteed. We are not responsible for delays caused by 
                        carriers, weather, customs, or other factors beyond our control. Risk of loss passes to you 
                        upon delivery to the carrier.
                    </p>

                    <h2>6. Returns and Refunds</h2>
                    <p>
                        We offer a 30-day return policy for unused items in original packaging. Items must be returned 
                        in their original condition. Certain items may be non-returnable for hygiene or safety reasons.
                    </p>
                    <p>
                        Refunds will be processed within 5-10 business days after we receive the returned item. 
                        Original shipping costs are non-refundable.
                    </p>

                    <h2>7. Intellectual Property</h2>
                    <p>
                        All content on our website, including text, images, logos, and graphics, is owned by 
                        TrailBlaze Outfitters or our licensors and is protected by copyright and trademark laws. 
                        You may not use our content without prior written permission.
                    </p>

                    <h2>8. User Content</h2>
                    <p>
                        By submitting reviews, comments, or other content to our website, you grant us a non-exclusive, 
                        royalty-free license to use, display, and distribute such content. You are responsible for 
                        ensuring your content does not violate any laws or third-party rights.
                    </p>

                    <h2>9. Disclaimer of Warranties</h2>
                    <p>
                        Our services are provided &quot;as is&quot; without warranties of any kind, either express or implied. 
                        We do not guarantee that our services will be uninterrupted, secure, or error-free.
                    </p>

                    <h2>10. Limitation of Liability</h2>
                    <p>
                        To the maximum extent permitted by law, TrailBlaze Outfitters shall not be liable for any 
                        indirect, incidental, special, consequential, or punitive damages arising from your use of 
                        our services.
                    </p>

                    <h2>11. Indemnification</h2>
                    <p>
                        You agree to indemnify and hold harmless TrailBlaze Outfitters from any claims, damages, 
                        or expenses arising from your violation of these terms or your use of our services.
                    </p>

                    <h2>12. Governing Law</h2>
                    <p>
                        These terms shall be governed by and construed in accordance with the laws of the State of 
                        Colorado, without regard to its conflict of law provisions.
                    </p>

                    <h2>13. Changes to Terms</h2>
                    <p>
                        We reserve the right to modify these terms at any time. Changes will be effective immediately 
                        upon posting. Your continued use of our services constitutes acceptance of the modified terms.
                    </p>

                    <h2>14. Contact Information</h2>
                    <p>
                        For questions about these Terms of Service, please contact us at:
                    </p>
                    <ul>
                        <li>Email: legal@trailblaze.com</li>
                        <li>Phone: 1-800-555-1234</li>
                        <li>Address: 123 Adventure Lane, Boulder, CO 80301</li>
                    </ul>
                </div>
            </div>
        </main>
    );
}