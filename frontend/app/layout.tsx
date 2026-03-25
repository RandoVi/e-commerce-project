import { headers } from "next/headers";
import "../styles/globals.css";
import MainLayoutStructure from "./components/MainLayoutStructure/MainLayoutStructure";
import Script from 'next/script';

export default async function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  const nonce = (await headers()).get('x-nonce') ?? '';
  return (
    <html>
      <head>
        <title>dot-com-retail</title>
        <meta name="description" content="E-commerce project" />
        <Script src="https://inaadress.maaamet.ee/inaadress/js/inaadress.min.js?d=20220510" strategy="afterInteractive" />
      </head>
      <body className="layoutContainer">
        <MainLayoutStructure>
          <main className="mainContent">{children}</main>
        </MainLayoutStructure>
      </body>
    </html>
  );
}

