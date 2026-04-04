import http from 'k6/http';
import { check, sleep } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

export const options = {
    vus: 1,
    duration: '10s',
    thresholds: {
        http_req_failed: ['rate<0.01'], // 1% failure rate max
        http_req_duration: ['p(95)<500'], // 500ms max
    },
};

export default function () {
    const responses = http.batch([
        ['GET', `${BASE_URL}/api/products?size=5`],
        ['GET', `${BASE_URL}/api/categories`],
        ['GET', `${BASE_URL}/api/health`],
    ]);

    check(responses[0], { 'products list 200': (r) => r.status === 200 });
    check(responses[1], { 'categories 200': (r) => r.status === 200 });
    check(responses[2], { 'health 200': (r) => r.status === 200 });

    sleep(1);
}

export function handleSummary(data) {
    const p95 = data.metrics.http_req_duration.values['p(95)'];
    const rps = data.metrics.http_reqs.values.rate;
    const failRate = data.metrics.http_req_failed.values.rate;
    let summary = '\n';
    summary += '╔══════════════════════════════════════════════════════════════╗\n';
    summary += '║                  SMOKE TEST SUMMARY REPORT                  ║\n';
    summary += '╚══════════════════════════════════════════════════════════════╝\n\n';
    summary += `> CURRENT p(95): ${p95.toFixed(2)} ms\n`;
    summary += `> THROUGHPUT: ${rps.toFixed(2)} req/s\n`;
    summary += `> FAILURE RATE: ${(failRate * 100).toFixed(2)}%\n\n`;
    if (failRate > 0.01) {
        summary += '!!! ALERT: Failure rate exceeded 1% !!!\n';
    } else {
        summary += 'INFO: All endpoints healthy.\n';
    }
    return {
        'stdout': summary
    };
}
