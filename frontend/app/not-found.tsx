"use client";

import "../styles/globals.css";
import Link from 'next/link';

export default function NotFound() {
  return (
    <div className="notFoundContainer">
      <div>
        <h1 style={{fontSize:'2rem',fontWeight:'700',marginBottom:'1rem'}}>404</h1>
        <h2 className="heading">Page Not Found</h2>
        <p className="description">The page you&apos;re looking for doesn&apos;t exist or has been moved.</p>
        <div>
          <Link href="/" className="homeLink">Go Home</Link>
          <Link href="/shop" className="homeLink">Browse Products</Link>
        </div>
      </div>
    </div>
  );
}
