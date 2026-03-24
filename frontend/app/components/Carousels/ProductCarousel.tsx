"use client";

import React, { useRef, useEffect, useState, JSX } from "react";
import Image from "next/image";
import styles from "./ProductCarousel.module.css";

type Offer = {
  img: string;
  title: string;
  desc: string;
};

const offers: Offer[] = [
  {
    img: "/api/files/1-400x400.jpg",
    title: "Shop Camping & Hiking",
    desc: "Tents, backpacks, sleeping bags, and more—you need to enjoy the wild.",
  },
  {
    img: "/api/files/2-400x400.jpg",
    title: "Get Moving",
    desc: "Outdoor bikes, shoes, and athletic gear for every adventure and sport.",
  },
  {
    img: "/api/files/82-400x400.jpg",
    title: "Best Deals",
    desc: "Save more with current outdoor gear sales and clearances.",
  },
  {
    img: "/api/files/121-400x400.jpg",
    title: "Gear Up",
    desc: "Shop the latest and greatest tool sets for the outdoors.",
  },
  {
    img: "/api/files/510-400x400.jpg",
    title: "For Nature",
    desc: "Eco-friendly gear to protect your favorite places.",
  },
];

export default function ProductCarousel(): JSX.Element {
  const [current, setCurrent] = useState<number>(0);
  const intervalRef = useRef<NodeJS.Timeout | null>(null);

  // Auto-cycle offers
  useEffect(() => {
    intervalRef.current = setInterval(() => {
      setCurrent((i) => (i + 1) % offers.length);
    }, 4000);
    return () => {
      if (intervalRef.current) clearInterval(intervalRef.current);
    };
  }, []);

  const nextOffer = (): void => {
    setCurrent((i) => (i + 1) % offers.length);
    resetInterval();
  };

  const prevOffer = (): void => {
    setCurrent((i) => (i - 1 + offers.length) % offers.length);
    resetInterval();
  };

  const resetInterval = (): void => {
    if (intervalRef.current) clearInterval(intervalRef.current);
    intervalRef.current = setInterval(() => {
      setCurrent((i) => (i + 1) % offers.length);
    }, 4000);
  };

  return (
    <section className={styles["carousel-section"]}>
      <div className={styles["carousel-container"]}>
        <button
          className={[styles.arrow, styles["arrow-left"]].join(" ")}
          aria-label="Previous offer"
          onClick={prevOffer}
        >
          &#8592;
        </button>
        <div
          className={styles.carousel}
          style={{ transform: `translateX(-${current * 100}%)` }}
        >
          {offers.map((offer, idx) => (
            <div className={styles["offer-card"]} key={idx}>
              <Image
                src={offer.img}
                alt={offer.title}
                width={400}
                height={400}
                style={{ objectFit: "cover", width: "100%", height: "auto" }}
                sizes="(max-width: 768px) 100vw, 400px"
                priority={idx === 0}
                unoptimized={offer.img.startsWith("/api/files/")}
              />
              <h2>{offer.title}</h2>
              <p>{offer.desc}</p>
            </div>
          ))}
        </div>
        <button
          className={[styles.arrow, styles["arrow-right"]].join(" ")}
          aria-label="Next offer"
          onClick={nextOffer}
        >
          &#8594;
        </button>
      </div>
    </section>
  );
}