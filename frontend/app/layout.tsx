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
    <html lang="en">
      <head>
        <title>Campers Inc - Outdoor Gear</title>
        <meta name="description" content="Quality camping and outdoor equipment" />
        <meta name="viewport" content="width=device-width, initial-scale=1" />
        <Script src="https://inaadress.maaamet.ee/inaadress/js/inaadress.min.js?d=20220510" strategy="afterInteractive" />
      </head>
      <body className="layoutContainer">
        <MainLayoutStructure>
          <div className="mainContent">{children}</div>
        </MainLayoutStructure>
      </body>
    </html>
  );
}

