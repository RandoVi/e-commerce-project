import Script from "next/script";

type Props = {
  loadV2?: boolean; // If you want v2 fallback
  nonce?: string; // CSP nonce
};

const v3Key = process.env.NEXT_PUBLIC_RECAPTCHA_V3_SITE_KEY!;
if (!v3Key) {
  throw new Error("Missing NEXT_PUBLIC_RECAPTCHA_V3_SITE_KEY env variable!");
}
export default function ReCaptchaScripts({ loadV2, nonce }: Props) {
  return (
    <>
      <Script
        src={`https://www.google.com/recaptcha/api.js?render=${v3Key}`}
        strategy="afterInteractive"
        nonce={nonce}
      />
    </>
  );
}