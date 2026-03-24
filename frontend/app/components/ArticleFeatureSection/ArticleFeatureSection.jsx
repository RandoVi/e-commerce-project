import styles from "./ArticleFeatureSection.module.css";

export default function ArticleFeatureSection() {
  return (
    <section className={styles.section}>
      <h2 className={styles.title}>
        Best Camping Gear Recommendations for 2026
      </h2>
      <p className={styles.description}>
        Planning your next adventure? Discover what seasoned campers always pack—from tents to cookware. Our 2026 guide covers the must-haves and why they matter.
      </p>
      <a href="/tips" className={styles.link}>
        Read Article
      </a>
    </section>
  );
}