import http from 'k6/http';
import { check, group, sleep } from 'k6';
import { Counter, Rate, Trend } from 'k6/metrics';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const AUTH_EMAIL = __ENV.AUTH_EMAIL || '';
const AUTH_PASSWORD = __ENV.AUTH_PASSWORD || '';

const EXPECTED_NORMAL_TPS = Number(__ENV.EXPECTED_NORMAL_TPS || 10);
const EXPECTED_PEAK_TPS = Number(__ENV.EXPECTED_PEAK_TPS || 20);

const transactions = new Counter('transactions');
const transactionSuccess = new Rate('transaction_success');
const flowDuration = new Trend('flow_duration_ms');
const guestFlowSuccess = new Rate('guest_flow_success');
const authFlowSuccess = new Rate('auth_flow_success');

export const options = {
  scenarios: {
    normal_operating: {
      executor: 'constant-arrival-rate',
      exec: 'mainFlow',
      rate: EXPECTED_NORMAL_TPS,
      timeUnit: '1s',
      duration: '2m',
      preAllocatedVUs: 30,
      maxVUs: 80,
    },
    peak_operating: {
      executor: 'constant-arrival-rate',
      exec: 'mainFlow',
      rate: EXPECTED_PEAK_TPS,
      timeUnit: '1s',
      startTime: '2m10s',
      duration: '2m',
      preAllocatedVUs: 50,
      maxVUs: 140,
    },
    concurrency_validation: {
      executor: 'constant-vus',
      exec: 'mainFlow',
      startTime: '4m20s',
      vus: 50,
      duration: '2m',
    },
  },
  thresholds: {
    http_req_duration: ['p(90)<2000', 'p(95)<3500'],
    transactions: ['rate>10'],
    'http_req_duration{scenario:concurrency_validation}': ['p(95)<3000'],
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

function requestProducts() {
  const listRes = http.get(`${BASE_URL}/api/products?page=0&size=12`);
  const listOk = check(listRes, {
    'products list status valid': (r) => r.status === 200,
  });

  if (!listOk) {
    return { ok: false, productId: null };
  }

  const payload = parseJsonBody(listRes);
  const products = Array.isArray(payload)
    ? payload
    : (payload && Array.isArray(payload.content) ? payload.content : []);

  const product = products.length > 0
    ? products[Math.floor(Math.random() * Math.min(8, products.length))]
    : null;

  return { ok: true, productId: product && product.id ? product.id : null };
}

function runBrowseFlow() {
  let ok = true;

  group('Browse Flow', () => {
    const products = requestProducts();
    ok = ok && products.ok;

    const categoryRes = http.get(`${BASE_URL}/api/categories`);
    ok = ok && check(categoryRes, {
      'categories status valid': (r) => r.status === 200,
    });

    if (products.productId) {
      const detailRes = http.get(`${BASE_URL}/api/products/${products.productId}`);
      ok = ok && check(detailRes, {
        'product detail status valid': (r) => r.status === 200,
      });
    }
  });

  return ok;
}

function runGuestCheckoutFlow() {
  let ok = true;
  let productId = null;
  let cartId = null;
  let paymentIntentId = null;

  group('Guest Checkout Flow', () => {
    const products = requestProducts();
    ok = ok && products.ok;
    productId = products.productId;

    if (!productId) {
      ok = false;
      return;
    }

    const addRes = http.post(
      `${BASE_URL}/api/cart/items`,
      JSON.stringify({ productId, quantity: 1 }),
      { headers: { 'Content-Type': 'application/json' } }
    );
    ok = ok && check(addRes, {
      'guest cart add valid': (r) => r.status === 200 || r.status === 201,
    });

    const cartRes = http.get(`${BASE_URL}/api/cart`);
    ok = ok && check(cartRes, {
      'guest cart fetch valid': (r) => r.status === 200,
    });

    const cartPayload = parseJsonBody(cartRes);
    cartId = cartPayload && cartPayload.id ? cartPayload.id : null;

    if (!cartId) {
      ok = false;
      return;
    }

    const guestEmail = `guest_${__VU}_${__ITER}_${Date.now()}@example.com`;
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

    ok = ok && check(checkoutRes, {
      'guest checkout valid': (r) => r.status === 200 || r.status === 201,
    });

    const checkoutPayload = parseJsonBody(checkoutRes);
    paymentIntentId = checkoutPayload && (checkoutPayload.paymentIntentId || checkoutPayload.payment_intent_id)
      ? (checkoutPayload.paymentIntentId || checkoutPayload.payment_intent_id)
      : null;

    if (!paymentIntentId) {
      ok = false;
      return;
    }

    const paymentRes = http.post(
      `${BASE_URL}/api/orders/confirm-payment?paymentIntentId=${encodeURIComponent(paymentIntentId)}`
    );
    ok = ok && check(paymentRes, {
      'guest payment confirm valid': (r) => r.status === 200 || r.status === 201,
    });
  });

  guestFlowSuccess.add(ok);
  return ok;
}

function runAuthCheckoutFlow() {
  if (!AUTH_EMAIL || !AUTH_PASSWORD) {
    authFlowSuccess.add(false);
    return false;
  }

  let ok = true;
  let cartId = null;
  let paymentIntentId = null;

  group('Authenticated Checkout Flow', () => {
    const loginRes = http.post(
      `${BASE_URL}/api/auth/login`,
      JSON.stringify({ email: AUTH_EMAIL, password: AUTH_PASSWORD }),
      { headers: { 'Content-Type': 'application/json' } }
    );

    ok = ok && check(loginRes, {
      'auth login valid': (r) => r.status === 200,
    });

    if (!ok) {
      return;
    }

    const products = requestProducts();
    ok = ok && products.ok;
    const productId = products.productId;

    if (!productId) {
      ok = false;
      return;
    }

    const addRes = http.post(
      `${BASE_URL}/api/cart/items`,
      JSON.stringify({ productId, quantity: 1 }),
      { headers: { 'Content-Type': 'application/json' } }
    );

    ok = ok && check(addRes, {
      'auth cart add valid': (r) => r.status === 200 || r.status === 201,
    });

    const cartRes = http.get(`${BASE_URL}/api/cart`);
    ok = ok && check(cartRes, {
      'auth cart fetch valid': (r) => r.status === 200,
    });

    const cartPayload = parseJsonBody(cartRes);
    cartId = cartPayload && cartPayload.id ? cartPayload.id : null;

    if (!cartId) {
      ok = false;
      return;
    }

    const checkoutRes = http.post(
      `${BASE_URL}/api/orders/checkout`,
      JSON.stringify({
        guestEmail: AUTH_EMAIL,
        cartId,
        shippingAddress: {
          firstName: 'Auth',
          lastName: 'User',
          addressLine1: '500 Auth Street',
          addressLine2: 'Suite 8',
          city: 'AuthCity',
          state: 'AU',
          postalCode: '54321',
          country: 'US',
          phone: '555-0139',
        },
        sameAsShipping: true,
      }),
      { headers: { 'Content-Type': 'application/json' } }
    );

    ok = ok && check(checkoutRes, {
      'auth checkout valid': (r) => r.status === 200 || r.status === 201,
    });

    const checkoutPayload = parseJsonBody(checkoutRes);
    paymentIntentId = checkoutPayload && checkoutPayload.paymentIntentId ? checkoutPayload.paymentIntentId : null;

    if (!paymentIntentId) {
      ok = false;
      return;
    }

    const paymentRes = http.post(
      `${BASE_URL}/api/orders/confirm-payment?paymentIntentId=${encodeURIComponent(paymentIntentId)}`
    );

    ok = ok && check(paymentRes, {
      'auth payment confirm valid': (r) => r.status === 200 || r.status === 201,
    });

    const ordersRes = http.get(`${BASE_URL}/api/orders/my-orders`);
    ok = ok && check(ordersRes, {
      'my orders reachable': (r) => r.status === 200,
    });

    http.post(`${BASE_URL}/api/auth/logout`);
  });

  authFlowSuccess.add(ok);
  return ok;
}

export function mainFlow() {
  const started = Date.now();
  transactions.add(1);

  const draw = Math.random();
  let success = false;

  if (draw < 0.2) {
    success = runBrowseFlow();
    flowDuration.add(Date.now() - started, { flow: 'browse' });
  } else if (draw < 0.8) {
    success = runGuestCheckoutFlow();
    flowDuration.add(Date.now() - started, { flow: 'guest_checkout' });
  } else {
    success = runAuthCheckoutFlow();
    if (!AUTH_EMAIL || !AUTH_PASSWORD) {
      success = runGuestCheckoutFlow();
      flowDuration.add(Date.now() - started, { flow: 'guest_checkout_fallback' });
    } else {
      flowDuration.add(Date.now() - started, { flow: 'auth_checkout' });
    }
  }

  transactionSuccess.add(success);
  sleep(Math.random() * 0.5 + 0.1);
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

  const reqP90 = getValue('http_req_duration', 'p(90)');
  const reqP95 = getValue('http_req_duration', 'p(95)');
  const reqFailRate = getRate('http_req_failed') * 100;
  const txRate = getValue('transactions', 'rate');
  const txSuccessRate = getRate('transaction_success') * 100;

  let summary = '\n';
  summary += '╔══════════════════════════════════════════════════════════════╗\n';
  summary += '║           PLATFORM CRITICAL LOAD TEST - SUMMARY             ║\n';
  summary += '╚══════════════════════════════════════════════════════════════╝\n\n';
  summary += 'SLA TARGETS\n';
  summary += `  - 90% requests <= 2s: ${reqP90.toFixed(2)}ms\n`;
  summary += `  - Error rate < 5%: ${(reqFailRate).toFixed(2)}%\n`;
  summary += `  - Transaction success >= 98%: ${txSuccessRate.toFixed(2)}%\n`;
  summary += `  - Throughput >= 10 TPS: ${txRate.toFixed(2)} TPS\n\n`;
  summary += 'EXPECTED THROUGHPUT PROFILE\n';
  summary += `  - Normal operating: ${EXPECTED_NORMAL_TPS} TPS target\n`;
  summary += `  - Peak load: ${EXPECTED_PEAK_TPS} TPS target\n`;
  summary += `  - Measured overall: ${txRate.toFixed(2)} TPS\n\n`;
  summary += 'OBSERVED LATENCY\n';
  summary += `  - p90: ${reqP90.toFixed(2)}ms\n`;
  summary += `  - p95: ${reqP95.toFixed(2)}ms\n`;

  return {
    stdout: summary,
  };
}
