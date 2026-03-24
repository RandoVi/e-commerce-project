"use client";

import "../styles/globals.css";

export default function NotFound() {
  return (
    <div className="notFoundContainer">
      <div>
        <h1 style={{fontSize:'2rem',fontWeight:'700',marginBottom:'1rem'}}>404</h1>
        <h2 className="heading">Page Not Found</h2>
        <p className="description">The page you're looking for doesn't exist or has been moved.</p>
        <div>
          <a href="/" className="homeLink">Go Home</a>
          <a href="/shop" className="homeLink">Browse Products</a>
        </div>
      </div>
    </div>
  );
}
