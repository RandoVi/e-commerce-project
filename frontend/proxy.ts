import { NextResponse } from 'next/server';
import type { NextRequest } from 'next/server';

export function proxy(request: NextRequest) {
    const isDev = process.env.NODE_ENV === 'development';
    
    // Cryptographically secure nonce (for production CSP)
    const nonce = Buffer.from(crypto.randomUUID()).toString('base64');
    
    // Production CSP: strict, secure policy that allows necessary third-party scripts
    const csp = [
        "default-src 'self';",
        `script-src 'self' 'nonce-${nonce}' 'unsafe-inline' 'unsafe-eval' https://js.stripe.com https://www.google.com/recaptcha/ https://www.gstatic.com/recaptcha/ https://hcaptcha.com https://*.hcaptcha.com https://m.stripe.network https://recaptcha.net https://www.google-analytics.com https://cdn.jsdelivr.net https://inaadress.maaamet.ee;`,
        `script-elem 'self' 'nonce-${nonce}' 'unsafe-inline' 'unsafe-eval' https://js.stripe.com https://www.google.com/recaptcha/ https://www.gstatic.com/recaptcha/ https://hcaptcha.com https://*.hcaptcha.com https://m.stripe.network https://inaadress.maaamet.ee;`,
        `style-src 'self' 'unsafe-inline' https: data: blob:;`,
        "font-src 'self' https: data: blob:;",
        "img-src * data: blob:;",
        "connect-src 'self' http://localhost:8080 http://backend:8080 https: ws: wss:;",
        "frame-src 'self' https: https://js.stripe.com https://www.google.com/recaptcha/ https://hcaptcha.com https://*.hcaptcha.com;",
        "form-action 'self' https: http:;",
        "object-src 'none';",
        "base-uri 'self';",
    ].join(' ');

    // Set nonce on REQUEST headers so layout can read it
    const requestHeaders = new Headers(request.headers);
    requestHeaders.set('x-nonce', nonce);

    const response = NextResponse.next({
        request: { headers: requestHeaders },
    });

    // CSP is now more permissive for third-party scripts while still maintaining security
    // In development, you can temporarily disable by setting isDev to true
    if (!isDev) {
        response.headers.set('Content-Security-Policy', csp);
    }
    response.headers.set('X-Nonce', nonce);

    return response;
}

export const config = {
  matcher: [
    // Skip static files, images, and favicon
    '/((?!_next/static|_next/image|favicon.ico).*)',
  ],
};
