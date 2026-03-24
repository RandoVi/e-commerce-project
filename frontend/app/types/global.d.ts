export {};

/*  TypeScript can't infer injected globals,
    Next.js can't load reCAPTCHA server-side.
    So we define it here.
*/
declare global {
  interface Window {
    grecaptcha?: any;
  }
}
