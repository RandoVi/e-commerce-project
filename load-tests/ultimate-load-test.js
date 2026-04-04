import http from 'k6/http';
import { check, group, sleep } from 'k6';
import { Rate } from 'k6/metrics';
import exec from 'k6/execution';

// Custom metrics to track breakpoint
const breakpointReached = new Rate('breakpoint_5s_crossed');

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const AUTH_ENABLED = __ENV.APP_AUTH_ENABLED !== 'false';
let breachLogged = false;

// Global options for extreme ramp up
export const options = {
    stages: [
        { duration: '1m', target: 100 },   // Warm up
        { duration: '2m', target: 500 },
        { duration: '2m', target: 1000 },
        { duration: '2m', target: 2000 },
        { duration: '3m', target: 3500 },
        { duration: '3m', target: 5000 },  // Extreme push
        { duration: '2m', target: 0 },     // Cool down
    ],
    thresholds: {
        'http_req_duration': ['p(95)<5000'], // Threshold for 5s breakpoint
    },
    summaryTrendStats: ['avg', 'min', 'med', 'max', 'p(90)', 'p(95)', 'p(99)'],
};

export default function () {
    // Generate a unique user for registration pressure (even if auth is bypassed at filter, we test the logic)
    const uniqueId = `user_${Date.now()}_${Math.floor(Math.random() * 1000000)}`;
    const email = `${uniqueId}@example.com`;
    const password = "Password123!";
    
    let userToken = null;

    if (AUTH_ENABLED) {
        group('Auth Flow Pressure', () => {
            // 1. Registration
            let regRes = http.post(`${BASE_URL}/api/auth/register`, JSON.stringify({
                email: email,
                password: password,
                fullName: "Load Test User",
                recaptchaToken: "mock-token",
                recaptchaVersion: "v3"
            }), { headers: { 'Content-Type': 'application/json' } });
            checkAndAbort(regRes, 'POST', '/api/auth/register');
            
            check(regRes, { 'registration 200': (r) => r.status === 200 });

            // 2. Login
            let loginRes = http.post(`${BASE_URL}/api/auth/login`, JSON.stringify({
                email: email,
                password: password
            }), { headers: { 'Content-Type': 'application/json' } });
            checkAndAbort(loginRes, 'POST', '/api/auth/login');
            
            if (loginRes.status === 200) {
                const cookies = loginRes.cookies['access_token'];
                if (cookies && cookies.length > 0) {
                    userToken = cookies[0].value;
                }
            }
            check(loginRes, { 'login 200': (r) => r.status === 200 });
            sleep(0.1);
        });
    }

    const headers = userToken ? {
        'Cookie': `access_token=${userToken}`,
        'Content-Type': 'application/json'
    } : { 'Content-Type': 'application/json' };

    group('Product Discovery', () => {
        // Search & Listing
        let res = http.get(`${BASE_URL}/api/products?page=${Math.floor(Math.random() * 5)}&size=20`);
        checkAndAbort(res, 'GET', '/api/products');
        check(res, { 'list 200': (r) => r.status === 200 });
        
        // Random Product detail
        const prodId = Math.floor(Math.random() * 100) + 1;
        res = http.get(`${BASE_URL}/api/products/${prodId}`);
        checkAndAbort(res, 'GET', '/api/products/{id}');
        check(res, { 'detail 200': (r) => r.status === 200 });

        // Recommendations
        res = http.get(`${BASE_URL}/api/recommendations/trending`);
        checkAndAbort(res, 'GET', '/api/recommendations/trending');
        check(res, { 'trending 200': (r) => r.status === 200 });

        sleep(Math.random() * 0.5 + 0.1);
    });

    group('Transaction Simulation', () => {
        const productId = Math.floor(Math.random() * 10) + 1;

        // Cart operations
        let res = http.post(`${BASE_URL}/api/cart/items`, JSON.stringify({
            productId,
            quantity: 1
        }), { headers: headers });
        checkAndAbort(res, 'POST', '/api/cart/items');
        check(res, { 'cart add non-500': (r) => r.status < 500 });

        res = http.get(`${BASE_URL}/api/cart`, { headers: headers });
        checkAndAbort(res, 'GET', '/api/cart');
        check(res, { 'cart get non-500': (r) => r.status < 500 });

        let cartId = null;
        if (res.status === 200) {
            try {
                const cart = JSON.parse(res.body);
                cartId = cart.id || null;
            } catch (e) {
                cartId = null;
            }
        }

        if (!cartId) {
            sleep(0.2);
            return;
        }

        // Checkout initiation
        res = http.post(`${BASE_URL}/api/orders/checkout`, JSON.stringify({
            guestEmail: `${uniqueId}@example.com`,
            cartId,
            shippingAddress: {
                firstName: 'Load',
                lastName: 'Tester',
                addressLine1: '100 Load Street',
                addressLine2: 'Suite 1',
                city: 'Stress City',
                state: 'ST',
                postalCode: '12345',
                country: 'US',
                phone: '555-0100'
            },
            sameAsShipping: true
        }), { headers: headers });
        checkAndAbort(res, 'POST', '/api/orders/checkout');
        check(res, { 'checkout non-500': (r) => r.status < 500 });

        sleep(0.2);
    });

    if (userToken && AUTH_ENABLED) {
        group('Session Cleanup', () => {
            const logoutRes = http.post(`${BASE_URL}/api/auth/logout`, null, { headers: headers });
            checkAndAbort(logoutRes, 'POST', '/api/auth/logout');
        });
    }

    // Track 5s breakpoint
        // noop here — per-request checks will register the metric and abort if threshold crossed
}

    // Helper: check response timings and abort the whole test if a request exceeds 5000ms
    function checkAndAbort(r, method, endpoint) {
        try {
            if (r && r.timings && r.timings.duration) {
                const d = r.timings.duration;
                breakpointReached.add(d > 5000);
                if (d > 5000) {
                    const elapsedMs = exec.instance.currentTestRunDuration;
                    if (!breachLogged) {
                        breachLogged = true;
                        console.error(
                            `[BREAKPOINT_CROSSED] duration_ms=${d.toFixed(2)} status=${r.status} method=${method} endpoint=${endpoint} vu=${exec.vu.idInTest} iter=${exec.vu.iterationInInstance} elapsed_ms=${elapsedMs}`
                        );
                    }
                    // Abort the whole test run with a clear message
                    exec.test.abort(`Abort: request duration ${d.toFixed(2)}ms exceeded 5000ms breakpoint (status=${r.status}, method=${method}, endpoint=${endpoint}, elapsedMs=${elapsedMs})`);
                }
            }
        } catch (e) {
            // swallow — don't let metric check break the VU
        }
    }

export function handleSummary(data) {
    const p95 = data.metrics.http_req_duration.values['p(95)'];
    const maxDuration = data.metrics.http_req_duration.values.max;
    const rps = data.metrics.http_reqs.values.rate;
    const failRate = data.metrics.http_req_failed.values.rate;
    const breakpointMetric = data.metrics.breakpoint_5s_crossed;
    const breakpointRate = breakpointMetric && breakpointMetric.values ? breakpointMetric.values.rate : 0;
    const crossed = maxDuration > 5000 || breakpointRate > 0;
    
    let summary = '\n';
    summary += '╔══════════════════════════════════════════════════════════════╗\n';
    summary += '║               ULTIMATE SYSTEM LOAD TEST REPORT               ║\n';
    summary += '╚══════════════════════════════════════════════════════════════╝\n\n';
    summary += `> BREAKPOINT TARGET: 5000ms (5s)\n`;
    summary += `> CURRENT p(95): ${p95.toFixed(2)} ms\n`;
    summary += `> MAX REQUEST DURATION: ${maxDuration.toFixed(2)} ms\n`;
    summary += `> THROUGHPUT: ${rps.toFixed(2)} req/s\n`;
    summary += `> FAILURE RATE: ${(failRate * 100).toFixed(2)}%\n\n`;
    
    if (crossed) {
        summary += '!!! ALERT: 5s BREAKPOINT CROSSED !!!\n';
    } else {
        summary += 'INFO: System remained within 5s performance envelope.\n';
    }
    
    return {
        'stdout': summary
    };
}
