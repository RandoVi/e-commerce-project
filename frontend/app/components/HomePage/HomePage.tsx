import styles from "./HomePage.module.css"
import BannerCarousel from "../Carousels/BannerCarousel"
import ProductCarousel from "../Carousels/ProductCarousel"
import ArticleFeatureSection from "../ArticleFeatureSection/ArticleFeatureSection"
import HeroSection from "../HeroSection/HeroSection"
import FeaturedProductsSection from "./FeaturedProductsSection"
import CategoriesSection from "./CategoriesSection"
import InfoSection from "./InfoSection"
import { ReactNode } from "react"

export default function HomePage({ children }: { children?: ReactNode }) {
  return (
    <main className={styles['main-section']}>
      {children || (
        <>
          <HeroSection />
          <BannerCarousel />
          <CategoriesSection />
          <FeaturedProductsSection />
          <ProductCarousel />
          <InfoSection />
          <ArticleFeatureSection />
        </>
      )}
    </main>
  );
}