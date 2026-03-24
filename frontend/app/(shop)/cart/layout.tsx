export default function CartLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <div className="cart-layout">
      <main>{children}</main>
    </div>
  );
}