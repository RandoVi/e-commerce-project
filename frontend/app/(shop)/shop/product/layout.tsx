export default function ProductLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <div className="product-layout">
      <main>{children}</main>
    </div>
  );
}