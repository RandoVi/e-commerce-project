import MainSection from "../../components/HomePage/HomePage";
import styles from "../../../styles/pages.module.css";

export default function About() {
    return (
        <MainSection>
            <div className={styles.heroBanner}>
                <h1>About TrailBlaze Outfitters</h1>
                <p>Your trusted partner for outdoor adventures since 2015</p>
            </div>

            <div className={styles.pageContainer}>
                <section className={styles.section}>
                    <h2 className={styles.sectionTitle}>Our Mission & Story</h2>
                    <div className={styles.sectionContent}>
                        <p style={{ fontSize: '1.25rem', color: '#2d6a2d', fontWeight: 600, marginBottom: '1.5rem', fontStyle: 'italic' }}>
                            "To empower every explorer to find their trail, summit their peaks, and connect with nature through high-quality, sustainable, and reliable outdoor gear."
                        </p>
                        <p>
                            Campers Inc was born from a simple idea: everyone deserves access to quality
                            outdoor gear that helps them explore, discover, and connect with nature. Founded by a
                            group of passionate hikers, campers, and outdoor enthusiasts, we started in a small
                            garage with a dream to make the outdoors accessible to all.
                        </p>
                        <p>
                            Today, we&apos;ve grown into a trusted destination for camping gear, hiking equipment,
                            and outdoor apparel. But our core mission remains the same: to equip adventurers of
                            all levels with reliable, sustainable, and affordable gear.
                        </p>
                    </div>
                </section>

                <section className={styles.section}>
                    <h2 className={styles.sectionTitle}>Our Values</h2>
                    <div className={styles.cardsGrid}>
                        <div className={styles.card}>
                            <div className={styles.cardIcon}>
                                <svg width="28" height="28" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                                    <path d="M12 2L2 7l10 5 10-5-10-5zM2 17l10 5 10-5M2 12l10 5 10-5" />
                                </svg>
                            </div>
                            <h3 className={styles.cardTitle}>Quality First</h3>
                            <p className={styles.cardText}>
                                We rigorously test every product we sell. If we wouldn&apos;t take it on our own adventures,
                                we won&apos;t sell it to you.
                            </p>
                        </div>
                        <div className={styles.card}>
                            <div className={styles.cardIcon}>
                                <svg width="28" height="28" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                                    <path d="M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0118 0z" />
                                    <circle cx="12" cy="10" r="3" />
                                </svg>
                            </div>
                            <h3 className={styles.cardTitle}>Sustainability</h3>
                            <p className={styles.cardText}>
                                We&apos;re committed to protecting the places we love. From eco-friendly packaging to
                                partnering with conservation organizations.
                            </p>
                        </div>
                        <div className={styles.card}>
                            <div className={styles.cardIcon}>
                                <svg width="28" height="28" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                                    <path d="M21 15a2 2 0 01-2 2H7l-4 4V5a2 2 0 012-2h14a2 2 0 012 2z" />
                                </svg>
                            </div>
                            <h3 className={styles.cardTitle}>Support Excellence</h3>
                            <p className={styles.cardText}>
                                Our team is dedicated to providing world-class support for every step of your journey.
                            </p>
                        </div>
                    </div>
                </section>

                <section className={styles.section}>
                    <h2 className={styles.sectionTitle}>Meet Our Leadership Team</h2>
                    <div className={styles.teamGrid}>
                        <div className={styles.teamMember}>
                            <div className={styles.teamAvatar}>SR</div>
                            <h4>Sarah Reynolds</h4>
                            <p>Founder & CEO</p>
                            <p style={{ fontSize: '0.85rem', color: '#6b7280', marginTop: '0.5rem' }}>Lifelong hiker and visionary behind our sustainable gear initiative.</p>
                        </div>
                        <div className={styles.teamMember}>
                            <div className={styles.teamAvatar}>MK</div>
                            <h4>Mike Kowalski</h4>
                            <p>Head of Products</p>
                            <p style={{ fontSize: '0.85rem', color: '#6b7280', marginTop: '0.5rem' }}>Expert in high-altitude equipment and performance testing.</p>
                        </div>
                        <div className={styles.teamMember}>
                            <div className={styles.teamAvatar}>JL</div>
                            <h4>Jamie Lin</h4>
                            <p>Customer Experience</p>
                            <p style={{ fontSize: '0.85rem', color: '#6b7280', marginTop: '0.5rem' }}>Dedicated to ensuring every adventurer has the support they need.</p>
                        </div>
                        <div className={styles.teamMember}>
                            <div className={styles.teamAvatar}>DR</div>
                            <h4>David Rodriguez</h4>
                            <p>Lead Trail Guide</p>
                            <p style={{ fontSize: '0.85rem', color: '#6b7280', marginTop: '0.5rem' }}>Veteran explorer with 20+ years of backcountry experience.</p>
                        </div>
                    </div>
                </section>

                <section className={styles.section}>
                    <h2 className={styles.sectionTitle}>Follow Our Journey</h2>
                    <div className={styles.cardsGrid}>
                        <div className={styles.card} style={{ textAlign: 'center' }}>
                            <a href="https://instagram.com" target="_blank" rel="noopener noreferrer" style={{ textDecoration: 'none', color: 'inherit' }}>
                                <h3 className={styles.cardTitle}>Instagram</h3>
                                <p className={styles.cardText}>Daily trail inspiration and community photos.</p>
                            </a>
                        </div>
                        <div className={styles.card} style={{ textAlign: 'center' }}>
                            <a href="https://facebook.com" target="_blank" rel="noopener noreferrer" style={{ textDecoration: 'none', color: 'inherit' }}>
                                <h3 className={styles.cardTitle}>Facebook</h3>
                                <p className={styles.cardText}>Join our outdoor discussion groups.</p>
                            </a>
                        </div>
                        <div className={styles.card} style={{ textAlign: 'center' }}>
                            <a href="https://twitter.com" target="_blank" rel="noopener noreferrer" style={{ textDecoration: 'none', color: 'inherit' }}>
                                <h3 className={styles.cardTitle}>X (Twitter)</h3>
                                <p className={styles.cardText}>Real-time updates and gear announcements.</p>
                            </a>
                        </div>
                    </div>
                </section>
            </div>
        </MainSection>
    );
}