import http from 'k6/http';
import { check, sleep } from 'k6';
import exec from 'k6/execution';
import { Counter, Gauge, Rate } from 'k6/metrics';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const BREAKPOINT_MS = Number(__ENV.BREAKPOINT_MS || 5000);
const MAX_CONCURRENCY_TARGET = Number(__ENV.MAX_CONCURRENCY_TARGET || 200);

const transactions = new Counter('transactions');
const transactionSuccess = new Rate('transaction_success');
const breakpointCrossed = new Rate('breakpoint_5s_crossed');
const safeConcurrencyUsers = new Gauge('safe_concurrency_users');
const activeConcurrencyUsers = new Gauge('active_concurrency_users');

let breachDetected = false;
let maxObservedConcurrency = 0;
let maxSafeBeforeBreach = 0;

export const options = {
  stages: [
    { duration: '30s', target: 20 },
    { duration: '45s', target: 40 },
    { duration: '45s', target: 60 },
    { duration: '45s', target: 80 },
    { duration: '45s', target: 100 },
    { duration: '45s', target: 120 },
    { duration: '45s', target: 140 },
    { duration: '45s', target: MAX_CONCURRENCY_TARGET },
    { duration: '30s', target: 0 },
  ],
  gracefulRampDown: '0s',
  thresholds: {
  },
  summaryTrendStats: ['avg', 'min', 'med', 'max', 'p(90)', 'p(95)', 'p(99)'],
};

function parseJsonBody(response) {
  try {
    return JSON.parse(response.body);
  } catch (e) {
    return null;
  }
}

function getActiveVUs() {
  const active = exec.instance && typeof exec.instance.vusActive === 'number'
    ? exec.instance.vusActive
    : exec.vu.idInTest;
  return active;
}

function updateConcurrencyMetrics() {
  const active = getActiveVUs();
  if (active > maxObservedConcurrency) {
    maxObservedConcurrency = active;
  }

  const safe = breachDetected ? maxSafeBeforeBreach : active;
  if (safe > maxSafeBeforeBreach) {
    maxSafeBeforeBreach = safe;
  }

  activeConcurrencyUsers.add(active);
  safeConcurrencyUsers.add(maxSafeBeforeBreach);
}

function checkBreakpointAndAbort(response, method, endpoint) {
  const duration = response && response.timings ? response.timings.duration : 0;
  const overThreshold = duration > BREAKPOINT_MS;
  breakpointCrossed.add(overThreshold);

  if (!overThreshold) {
    return;
  }

  breachDetected = true;
  const active = getActiveVUs();
  maxSafeBeforeBreach = Math.max(maxSafeBeforeBreach, Math.max(0, active - 1));
  safeConcurrencyUsers.add(maxSafeBeforeBreach);

  const elapsedMs = exec.instance.currentTestRunDuration;
  console.error(
    `[CHECKOUT_BREAKPOINT_CROSSED] duration_ms=${duration.toFixed(2)} status=${response.status} method=${method} endpoint=${endpoint} active_vus=${active} safe_before_breach=${maxSafeBeforeBreach} elapsed_ms=${elapsedMs}`
  );

  exec.test.abort(
    `Abort: response duration ${duration.toFixed(2)}ms exceeded ${BREAKPOINT_MS}ms (endpoint=${endpoint}, activeVUs=${active}, safeBeforeBreach=${maxSafeBeforeBreach})`
  );
}

function randomProductId(payload) {
  const products = Array.isArray(payload)
    ? payload
    : (payload && Array.isArray(payload.content) ? payload.content : []);

  if (products.length === 0) {
    return null;
  }

  const candidate = products[Math.floor(Math.random() * Math.min(products.length, 8))];
  return candidate && candidate.id ? candidate.id : null;
}

export default function () {
  transactions.add(1);
  updateConcurrencyMetrics();

  let ok = true;

  const productsRes = http.get(`${BASE_URL}/api/products?page=0&size=12`);
  checkBreakpointAndAbort(productsRes, 'GET', '/api/products');
  ok = ok && check(productsRes, {
    'products response valid': (r) => r.status === 200,
  });

  const productId = productsRes.status === 200 ? randomProductId(parseJsonBody(productsRes)) : null;
  if (!productId) {
    transactionSuccess.add(false);
    sleep(0.1);
    return;
  }

  const addRes = http.post(
    `${BASE_URL}/api/cart/items`,
    JSON.stringify({ productId, quantity: 1 }),
    { headers: { 'Content-Type': 'application/json' } }
  );
  checkBreakpointAndAbort(addRes, 'POST', '/api/cart/items');
  ok = ok && check(addRes, {
    'cart add response valid': (r) => r.status === 200 || r.status === 201,
  });

  const cartRes = http.get(`${BASE_URL}/api/cart`);
  checkBreakpointAndAbort(cartRes, 'GET', '/api/cart');
  ok = ok && check(cartRes, {
    'cart fetch response valid': (r) => r.status === 200,
  });

  const cartPayload = parseJsonBody(cartRes);
  const cartId = cartPayload && cartPayload.id ? cartPayload.id : null;
  if (!cartId) {
    transactionSuccess.add(false);
    sleep(0.1);
    return;
  }

  const guestEmail = `checkout_${__VU}_${__ITER}_${Date.now()}@example.com`;
  const checkoutRes = http.post(
    `${BASE_URL}/api/orders/checkout`,
    JSON.stringify({
      guestEmail,
      cartId,
      shippingAddress: {
        firstName: 'Load',
        lastName: 'Guest',
        addressLine1: '123 Main Street',
        addressLine2: 'Unit 2',
        city: 'PerfCity',
        state: 'PF',
        postalCode: '12345',
        country: 'US',
        phone: '555-0101',
      },
      sameAsShipping: true,
    }),
    { headers: { 'Content-Type': 'application/json' } }
  );
  checkBreakpointAndAbort(checkoutRes, 'POST', '/api/orders/checkout');
  ok = ok && check(checkoutRes, {
    'checkout response valid': (r) => r.status === 200 || r.status === 201,
  });

  const checkoutPayload = parseJsonBody(checkoutRes);
  const paymentIntentId = checkoutPayload && (checkoutPayload.paymentIntentId || checkoutPayload.payment_intent_id)
    ? (checkoutPayload.paymentIntentId || checkoutPayload.payment_intent_id)
    : null;

  if (!paymentIntentId) {
    transactionSuccess.add(false);
    sleep(0.1);
    return;
  }

  const confirmRes = http.post(
    `${BASE_URL}/api/orders/confirm-payment?paymentIntentId=${encodeURIComponent(paymentIntentId)}`
  );
  checkBreakpointAndAbort(confirmRes, 'POST', '/api/orders/confirm-payment');
  ok = ok && check(confirmRes, {
    'confirm payment response valid': (r) => r.status === 200 || r.status === 201,
  });

  transactionSuccess.add(ok);
  sleep(0.1);
}

export function handleSummary(data) {
  const getValue = (metricName, key) => {
    const metric = data.metrics[metricName];
    if (!metric) {
      return 0;
    }
    if (metric.values && metric.values[key] != null) {
      return metric.values[key];
    }
    if (metric[key] != null) {
      return metric[key];
    }
    return 0;
  };

  const getRate = (metricName) => {
    const metric = data.metrics[metricName];
    if (!metric) {
      return 0;
    }
    if (metric.values && metric.values.rate != null) {
      return metric.values.rate;
    }
    if (metric.rate != null) {
      return metric.rate;
    }
    if (metric.values && metric.values.value != null) {
      return metric.values.value;
    }
    if (metric.value != null) {
      return metric.value;
    }
    return 0;
  };

  const p95 = getValue('http_req_duration', 'p(95)');
  const p99 = getValue('http_req_duration', 'p(99)');
  const max = getValue('http_req_duration', 'max');
  const reqRate = getValue('http_reqs', 'rate');
  const txRate = getValue('transactions', 'rate');
  const failRate = getRate('http_req_failed') * 100;
  const successRate = getRate('transaction_success') * 100;
  const safeUsers = getValue('safe_concurrency_users', 'max') || maxSafeBeforeBreach;
  const activeUsers = getValue('active_concurrency_users', 'max') || maxObservedConcurrency;

  let summary = '\n';
  summary += '╔══════════════════════════════════════════════════════════════╗\n';
  summary += '║   CHECKOUT CONCURRENCY BREAKPOINT TEST (5s LATENCY LIMIT)   ║\n';
  summary += '╚══════════════════════════════════════════════════════════════╝\n\n';
  summary += `Breakpoint target: ${BREAKPOINT_MS}ms\n`;
  summary += `Max safe checkout users before >${BREAKPOINT_MS}ms: ${safeUsers.toFixed(0)}\n`;
  summary += `Max observed concurrent users: ${activeUsers.toFixed(0)}\n`;
  summary += `Request throughput: ${reqRate.toFixed(2)} req/s\n`;
  summary += `Transaction throughput: ${txRate.toFixed(2)} tx/s\n`;
  summary += `Transaction success rate: ${successRate.toFixed(2)}%\n`;
  summary += `Error rate: ${failRate.toFixed(2)}%\n`;
  summary += `Latency p95/p99/max: ${p95.toFixed(2)}ms / ${p99.toFixed(2)}ms / ${max.toFixed(2)}ms\n`;

  return {
    stdout: summary,
  };
}
