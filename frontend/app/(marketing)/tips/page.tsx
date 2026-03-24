import MainSection from "../../components/HomePage/HomePage";
import styles from "../../../styles/pages.module.css";
import Link from "next/link";

const articles = [
    {
        id: 1,
        title: "10 Essential Items for Your First Camping Trip",
        excerpt: "New to camping? Make sure you don't forget these must-have items that will make your outdoor experience comfortable and safe.",
        category: "Beginner",
        date: "Jan 15, 2026",
        readTime: "5 min read",
        image: "https://picsum.photos/800/600?random=1"
    },
    {
        id: 2,
        title: "How to Choose the Perfect Hiking Boots",
        excerpt: "Your feet are your most important tool on the trail. Learn how to find boots that fit perfectly and last for years.",
        category: "Gear Guide",
        date: "Jan 10, 2026",
        readTime: "7 min read",
        image: "https://picsum.photos/800/600?random=2"
    },
    {
        id: 3,
        title: "Leave No Trace: 7 Principles Every Camper Should Know",
        excerpt: "Protect our wild spaces for future generations by following these essential outdoor ethics guidelines.",
        category: "Ethics",
        date: "Jan 5, 2026",
        readTime: "6 min read",
        image: "https://picsum.photos/800/600?random=3"
    },
    {
        id: 4,
        title: "Winter Camping: Stay Warm in Cold Conditions",
        excerpt: "Don't let cold weather keep you indoors. Master these techniques for comfortable winter camping adventures.",
        category: "Advanced",
        date: "Dec 28, 2025",
        readTime: "8 min read",
        image: "https://picsum.photos/800/600?random=4"
    },
    {
        id: 5,
        title: "Campfire Cooking: 15 Easy Recipes",
        excerpt: "Elevate your camp meals beyond hot dogs and s'mores with these delicious and easy-to-make recipes.",
        category: "Cooking",
        date: "Dec 20, 2025",
        readTime: "10 min read",
        image: "https://picsum.photos/800/600?random=5"
    },
    {
        id: 6,
        title: "Backpacking Light: Reduce Your Pack Weight",
        excerpt: "Every ounce counts on long trails. Learn how to cut weight without sacrificing comfort or safety.",
        category: "Gear Guide",
        date: "Dec 15, 2025",
        readTime: "9 min read",
        image: "https://picsum.photos/800/600?random=6"
    }
];

export default function Tips() {
    return (
        <MainSection>
            <div className={styles.heroBanner}>
                <h1>Outdoor Tips & Guides</h1>
                <p>Expert advice to help you make the most of your adventures</p>
            </div>

            <div className={styles.pageContainer}>
                <section className={styles.section}>
                    <h2 className={styles.sectionTitle}>Featured Articles</h2>
                    <div className={styles.articlesGrid}>
                        {articles.map(article => (
                            <article key={article.id} className={styles.articleCard}>
                                <div
                                    className={styles.articleImage}
                                    style={{ backgroundImage: `url(${article.image})` }}
                                >
                                    <span className={styles.articleCategory}>{article.category}</span>
                                </div>
                                <div className={styles.articleContent}>
                                    <h3>{article.title}</h3>
                                    <p>{article.excerpt}</p>
                                    <div className={styles.articleMeta}>
                                        <span>{article.date} · {article.readTime}</span>
                                        <Link href={`/tips/${article.id}`} className={styles.readMore}>
                                            Read More →
                                        </Link>
                                    </div>
                                </div>
                            </article>
                        ))}
                    </div>
                </section>

                <section className={styles.section}>
                    <h2 className={styles.sectionTitle}>Browse by Category</h2>
                    <div className={styles.cardsGrid}>
                        <div className={styles.card}>
                            <div className={styles.cardIcon}>
                                <svg width="28" height="28" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                                    <path d="M12 2L2 7l10 5 10-5-10-5zM2 17l10 5 10-5M2 12l10 5 10-5" />
                                </svg>
                            </div>
                            <h3 className={styles.cardTitle}>Beginner Guides</h3>
                            <p className={styles.cardText}>Start your outdoor journey with foundational knowledge and tips.</p>
                        </div>
                        <div className={styles.card}>
                            <div className={styles.cardIcon}>
                                <svg width="28" height="28" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                                    <path d="M14.7 6.3a1 1 0 000 1.4l1.6 1.6a1 1 0 001.4 0l3.77-3.77a6 6 0 01-7.94 7.94l-6.91 6.91a2.12 2.12 0 01-3-3l6.91-6.91a6 6 0 017.94-7.94l-3.76 3.76z" />
                                </svg>
                            </div>
                            <h3 className={styles.cardTitle}>Gear Reviews</h3>
                            <p className={styles.cardText}>In-depth reviews and comparisons of outdoor equipment.</p>
                        </div>
                        <div className={styles.card}>
                            <div className={styles.cardIcon}>
                                <svg width="28" height="28" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                                    <path d="M21 10c0 7-9 13-9 13s-9-6-9-13a9 9 0 0118 0z" />
                                    <circle cx="12" cy="10" r="3" />
                                </svg>
                            </div>
                            <h3 className={styles.cardTitle}>Trail Guides</h3>
                            <p className={styles.cardText}>Discover amazing trails and destinations across the country.</p>
                        </div>
                        <div className={styles.card}>
                            <div className={styles.cardIcon}>
                                <svg width="28" height="28" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                                    <path d="M12 2a10 10 0 100 20 10 10 0 000-20z" />
                                    <path d="M12 6v6l4 2" />
                                </svg>
                            </div>
                            <h3 className={styles.cardTitle}>Safety Tips</h3>
                            <p className={styles.cardText}>Stay safe with our comprehensive safety and survival guides.</p>
                        </div>
                    </div>
                </section>
            </div>
        </MainSection>
    );
}