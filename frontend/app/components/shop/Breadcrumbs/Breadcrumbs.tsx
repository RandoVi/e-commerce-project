import Link from "next/link";
import styles from "./Breadcrumbs.module.css";

export default function Breadcrumbs({ categories }: { categories: string[] }) {
  const basePath = "/shop";
  let pathSoFar = basePath;
  
  return (
    <nav aria-label="breadcrumb" className={styles.breadcrumb}>
      <ul className={styles.list}>
        <li className={styles.item}>
          <Link href={basePath} className={styles.link}>Shop</Link>
        </li>
        {categories.map((segment, i) => {
          // Segment is already URL-encoded from route params, use as-is for path
          pathSoFar += `/${segment}`;
          const isLast = i === categories.length - 1;
          // Decode for display
          const displayName = decodeURIComponent(segment);
          return (
            <li key={i} className={styles.item}>
              <span className={styles.separator}>/</span>
              {isLast ? (
                <span className={styles.current}>
                  {displayName.charAt(0).toUpperCase() + displayName.slice(1)}
                </span>
              ) : (
                <Link href={pathSoFar} className={styles.link}>
                  {displayName.charAt(0).toUpperCase() + displayName.slice(1)}
                </Link>
              )}
            </li>
          );
        })}
      </ul>
    </nav>
  );
}
