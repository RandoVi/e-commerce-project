
import Link from "next/link"
import styles from "./HeroSection.module.css"

export default function HeroSection() {
    return(
        <div className={styles.hero}>
        <div className={styles["hero-content"]}>
          <h1>Gear Up for Adventure</h1>
          <p>Explore premium outdoor gear and clothing for your next journey.<br></br>
            Shop trusted brands & support a life outdoors.</p>
          <Link href="/shop" className={styles.shopLink}>
            <button>Shop Now</button>
          </Link>
        </div>
      </div>
    )
}
