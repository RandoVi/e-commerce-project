// hooks/useRecaptchaScript.ts
import { useEffect, useState } from 'react';


export function useRecaptchaScript(v3Key: string, nonce?: string) {
  const [isLoaded, setIsLoaded] = useState(false);
  const [hasError, setHasError] = useState(false);

  useEffect(() => {
    // Check if already loaded
    if (window.grecaptcha) {
      console.log("✅ reCAPTCHA already loaded");
      setIsLoaded(true);
      return;
    }

    // Check if script tag already exists
    const existingScript = document.querySelector('script[src*="recaptcha"]');
    if (existingScript) {

      const startTime = Date.now();
      const timeoutMs = 10000; // 10 seconds

      console.log("⏳ reCAPTCHA script tag exists, waiting...");
      const checkLoaded = setInterval(() => {
        if (window.grecaptcha) {
          clearInterval(checkLoaded);
          setIsLoaded(true);
        }

        if (Date.now() - startTime > timeoutMs) {
          clearInterval(checkLoaded);
          console.error("❌ reCAPTCHA load timed out");
          setHasError(true);
        }
      }, 100);

      //On unmount
      return () => clearInterval(checkLoaded);
    }

    // Load script
    console.log("📥 Loading reCAPTCHA script...");
    const script = document.createElement('script');
    script.src = `https://www.google.com/recaptcha/api.js?render=${v3Key}`;
    script.async = true;
    script.defer = true;
    if (nonce) script.nonce = nonce;

    script.onload = () => {
      console.log("✅ reCAPTCHA script loaded successfully");
      setIsLoaded(true);
    };

    script.onerror = () => {
      console.error("❌ reCAPTCHA script failed to load");
      setHasError(true);
    };

    document.head.appendChild(script);
  }, [v3Key, nonce]);

  return { isLoaded, hasError };
}