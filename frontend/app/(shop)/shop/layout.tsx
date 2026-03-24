import styles from "../../../styles/shop.module.css"

export default function ShopLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <div className={styles["shop-layout"]}>
      <main className={styles["main-content"]}>{children}</main>
    </div>
  );
}