import http from 'k6/http';
import { check, sleep } from 'k6';
import exec from 'k6/execution';
import { Rate } from 'k6/metrics';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const breakpointCrossed = new Rate('breakpoint_5s_crossed');
let breachLogged = false;

export const options = {
    stages: [
        { duration: '5s', target: 300 },
        { duration: '10s', target: 1500 },
        { duration: '10s', target: 2500 },
    ],
    gracefulRampDown: '0s',
    thresholds: {
        'http_req_duration': ['p(95)<5000'],
    },
    summaryTrendStats: ['avg', 'min', 'med', 'max', 'p(90)', 'p(95)', 'p(99)'],
};

function checkAndAbort(response, method, endpoint) {
    const duration = response && response.timings ? response.timings.duration : 0;
    const overThreshold = duration > 5000;
    breakpointCrossed.add(overThreshold);

    if (overThreshold) {
        const elapsedMs = exec.instance.currentTestRunDuration;
        if (!breachLogged) {
            breachLogged = true;
            console.error(
                `[BREAKPOINT_CROSSED] duration_ms=${duration.toFixed(2)} status=${response.status} method=${method} endpoint=${endpoint} vu=${exec.vu.idInTest} iter=${exec.vu.iterationInInstance} elapsed_ms=${elapsedMs}`
            );
        }
        exec.test.abort(`Abort: request duration ${duration.toFixed(2)}ms exceeded 5000ms breakpoint (status=${response.status}, method=${method}, endpoint=${endpoint}, elapsedMs=${elapsedMs})`);
    }
}

export default function () {
    const productRes = http.get(`${BASE_URL}/api/products?page=0&size=20`);
    checkAndAbort(productRes, 'GET', '/api/products');
    check(productRes, {
        'products status valid': (r) => r.status === 200 || r.status === 429,
    });

    const checkoutRes = http.post(
        `${BASE_URL}/api/orders/checkout`,
        JSON.stringify({
            email: `vu_${__VU}_${__ITER}@example.com`,
            shippingAddress: {
                firstName: 'Load',
                lastName: 'Test',
                street: '123 Test St',
                city: 'Test City',
                state: 'TS',
                postalCode: '12345',
                country: 'US',
                phone: '555-0100',
            },
            shippingMethod: 'standard',
        }),
        {
            headers: {
                'Content-Type': 'application/json',
                'X-Forwarded-For': `10.0.${__VU % 255}.${(__ITER % 250) + 1}`,
            },
        }
    );
    checkAndAbort(checkoutRes, 'POST', '/api/orders/checkout');
    check(checkoutRes, {
        'checkout status valid': (r) => r.status === 200 || r.status === 201 || r.status === 400 || r.status === 429,
    });

    const healthRes = http.get(`${BASE_URL}/api/health`);
    checkAndAbort(healthRes, 'GET', '/api/health');
    check(healthRes, {
        'health status valid': (r) => r.status === 200 || r.status === 429,
    });

    sleep(0.05);
}

export function handleSummary(data) {
    const durationMetric = data.metrics.http_req_duration.values;
    const reqsMetric = data.metrics.http_reqs.values;
    const iterMetric = data.metrics.iterations.values;
    const failMetric = data.metrics.http_req_failed.values;
    const crossedMetric = data.metrics.breakpoint_5s_crossed;

    const p95 = durationMetric['p(95)'];
    const max = durationMetric.max;
    const reqRate = reqsMetric.rate;
    const iterRate = iterMetric.rate;
    const failRate = failMetric.rate;
    const crossedRate = crossedMetric && crossedMetric.values ? crossedMetric.values.rate : 0;
    const crossed = max > 5000 || crossedRate > 0;

    let summary = '\n';
    summary += '╔══════════════════════════════════════════════════════════════╗\n';
    summary += '║             5s BREAKPOINT LOAD TEST - EVIDENCE              ║\n';
    summary += '╚══════════════════════════════════════════════════════════════╝\n\n';
    summary += `> TARGET: 5000ms\n`;
    summary += `> p(95): ${p95.toFixed(2)} ms\n`;
    summary += `> MAX: ${max.toFixed(2)} ms\n`;
    summary += `> THROUGHPUT: ${reqRate.toFixed(2)} req/s\n`;
    summary += `> TRANSACTION THROUGHPUT: ${iterRate.toFixed(2)} iter/s\n`;
    summary += `> FAILURE RATE: ${(failRate * 100).toFixed(2)}%\n\n`;

    if (crossed) {
        summary += 'STATUS: BREAKPOINT REACHED (>= 5s)\n';
    } else {
        summary += 'STATUS: BREAKPOINT NOT REACHED (< 5s)\n';
    }

    return { stdout: summary };
}
