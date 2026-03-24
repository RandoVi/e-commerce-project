"use client";
import { useEffect, useRef, useState, useCallback } from "react";
import ReCaptchaScripts from "../services/reCaptchaScripts";
import styles from "../../styles/auth.module.css";

type RecaptchaFormProps = {
  onToken: (token: string, version: "v2" | "v3") => void;
  forceV2?: boolean;
  action?: string;
  nonce?: string;
};

export default function RecaptchaForm({
  onToken,
  forceV2 = false,
  action = "register",
  nonce = "",
}: RecaptchaFormProps) {
  const [needsV2, setNeedsV2] = useState(forceV2);
  const [isLoading, setIsLoading] = useState(false);
  const v2Ref = useRef<HTMLDivElement | null>(null);
  const v2WidgetId = useRef<number | null>(null);
  const isRenderingV2 = useRef(false);
  const hasAttemptedV3 = useRef(false);

  const v3Key = process.env.NEXT_PUBLIC_RECAPTCHA_V3_SITE_KEY!;
  const v2Key = process.env.NEXT_PUBLIC_RECAPTCHA_V2_SITE_KEY;

  // Use ReCaptchaScripts to inject the script
  // Track scriptLoaded and hasError manually
  const [scriptLoaded, setScriptLoaded] = useState(false);
  const [hasError, setHasError] = useState(false);

  useEffect(() => {
    // Listen for script load/error events
    const scriptSelector = `script[src*='recaptcha']`;
    const script = document.querySelector(scriptSelector);
    if (script) {
      script.addEventListener('load', () => setScriptLoaded(true));
      script.addEventListener('error', () => setHasError(true));
      if (window.grecaptcha) setScriptLoaded(true);
    }
    return () => {
      if (script) {
        script.removeEventListener('load', () => setScriptLoaded(true));
        script.removeEventListener('error', () => setHasError(true));
      }
    };
  }, []);

  // If script fails to load, fallback to v2
  useEffect(() => {
    if (hasError) {
      console.error("Script loading failed, falling back to v2");
      setNeedsV2(true);
    }
  }, [hasError]);

  useEffect(() => {
    if (forceV2) {
      console.log("Force V2 triggered from parent");
      setNeedsV2(true);
    }
  }, [forceV2]);

  const executeV3 = useCallback(async () => {
    if (forceV2) {
      console.log("V3 skipped: forceV2 is true");
      return;
    }

    if (!scriptLoaded) {
      console.log("V3 skipped: script not loaded yet");
      return;
    }

    if (hasAttemptedV3.current) {
      console.log("V3 skipped: already executed");
      return;
    }

    hasAttemptedV3.current = true;
    setIsLoading(true);
    console.log("🔐 Executing V3...");

    try {
      await new Promise<void>((resolve) => window.grecaptcha.ready(resolve));
      const token = await window.grecaptcha.execute(v3Key, { action });

      console.log("✅ V3 token received");
      onToken(token, "v3");

    } catch (error) {
      const err = error instanceof Error ? error : new Error("v3 execution failed");
      console.error("❌ reCAPTCHA v3 failed:", err);
      setNeedsV2(true);
      hasAttemptedV3.current = false;
    } finally {
      setIsLoading(false);
    }
  }, [v3Key, action, onToken, forceV2, scriptLoaded]);

  // Render v2 if needed
  useEffect(() => {
    if (!needsV2 || !scriptLoaded || !v2Ref.current) return;

    if (isRenderingV2.current || v2WidgetId.current !== null) {
      console.log("V2 already rendered, skipping");
      return;
    }

    isRenderingV2.current = true;
    console.log("🔐 Rendering V2...");

    try {
      v2WidgetId.current = window.grecaptcha.render(v2Ref.current, {
        sitekey: v2Key,
        callback: (token: string) => {
          console.log("✅ V2 token received");
          onToken(token, "v2");
        },
        "error-callback": () => console.error("❌ reCAPTCHA v2 error"),
        "expired-callback": () => {
          if (v2WidgetId.current !== null) {
            window.grecaptcha.reset(v2WidgetId.current);
          }
        },
      });
      console.log("✅ V2 rendered successfully");
    } catch (error) {
      console.error("❌ Failed to render V2:", error);
      isRenderingV2.current = false;
    }
  }, [needsV2, scriptLoaded, v2Key, onToken]);

  /*To avoid rechecking when registration page remounts on typing */
  const executeV3Ref = useRef(executeV3);
  executeV3Ref.current = executeV3;

  useEffect(() => {
    if (scriptLoaded && !forceV2 && !hasAttemptedV3.current) {
      console.log("Script loaded, executing V3");
      executeV3Ref.current();
    }
  }, [scriptLoaded, forceV2]);

  useEffect(() => {
    document.body.classList.remove("hide-recaptcha-badge");

    return () => {
      document.body.classList.add("hide-recaptcha-badge");
    };
  }, []);

  // Cleanup
  useEffect(() => {
    return () => {
      if (v2WidgetId.current !== null && window.grecaptcha) {
        try {
          window.grecaptcha.reset(v2WidgetId.current);
        } catch (error) {
          console.error("Failed to reset:", error);
        }
      }

      v2WidgetId.current = null;
      isRenderingV2.current = false;
      console.log("Cleanup complete")
    };
  }, []);

  if (!scriptLoaded && !hasError) {
    return <>
      <ReCaptchaScripts nonce={nonce} />
      <div className="text-sm text-gray-500">Loading security verification...</div>
    </>;
  }

  if (isLoading) {
    return <>
      <ReCaptchaScripts nonce={nonce} />
      <div className="text-sm text-gray-500">Verifying...</div>
    </>;
  }

  // Hide v2 reCaptcha if v2Key is not available
  if (needsV2 && v2Key && v2Key.trim() !== "") {
    return (
      <>
        <ReCaptchaScripts nonce={nonce} />
        <div>
          <div ref={v2Ref} className={styles.reCaptcha} />
        </div>
      </>
    );
  }
  return null;
}