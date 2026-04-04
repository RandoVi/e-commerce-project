"use client";
import React, { useState, useEffect, useRef, JSX } from "react";
import Link from "next/link";
import styles from "./BannerCarousel.module.css";
import Image from "next/image";

type Banner = {
  img: string;
  title: string;
  desc: string;
  cta: string;
  link: string;
};

const banners: Banner[] = [
  { img: "/banner1.jpg", title: "Winter Sale!", desc: "Save up to 40% on select gear.", cta: "Shop Sale", link: "/shop" },
  { img: "/banner2.jpg", title: "Camping Essentials", desc: "Gear up for adventure.", cta: "Explore", link: "/shop" },
  { img: "/banner3.jpg", title: "Join as a Member", desc: "Earn rewards for every purchase.", cta: "Learn More", link: "/about" }
];

export default function BannerCarousel(): JSX.Element {
  const [current, setCurrent] = useState<number>(0);
  const intervalRef = useRef<NodeJS.Timeout | null>(null);

  useEffect(() => {
    intervalRef.current = setInterval(() => setCurrent(i => (i + 1) % banners.length), 7000);

    return () => {
      if (intervalRef.current) clearInterval(intervalRef.current);
    };
  }, []);

  const goTo = (idx: number): void => {
    setCurrent(idx);
    resetInterval();
  };

  const prev = (): void => goTo((current - 1 + banners.length) % banners.length);
  const next = (): void => goTo((current + 1) % banners.length);

  function resetInterval(): void {
    if (intervalRef.current) clearInterval(intervalRef.current);
    intervalRef.current = setInterval(() => setCurrent(i => (i + 1) % banners.length), 7000);
  }

  return (
    <div className={styles.bannerCarousel}>
      <button className={`${styles.arrow} ${styles.left}`} onClick={prev} aria-label="Previous banner">
        &#8592;
      </button>
      <div
        className={styles.inner}
        style={{
          width: "100%",
          transform: `translateX(-${current * 100}%)`,
        }}
      >
        {banners.map((b, i) => (
          <div className={styles.banner} key={i} style={{ position: "relative" }}>
            <Image
              src={b.img}
              alt={b.title}
              fill
              sizes="100vw"
              style={{ objectFit: "cover" }}
              priority={i === 0} // preload the first image for above-the-fold
            />
            <div className={styles.overlay}>
              <h2>{b.title}</h2>
              <p>{b.desc}</p>
              <Link href={b.link} className={styles.ctaButton}>
                {b.cta}
              </Link>
            </div>
          </div>
        ))}
      </div>
      <button className={`${styles.arrow} ${styles.right}`} onClick={next} aria-label="Next banner">
        &#8594;
      </button>
    </div>
  );
}