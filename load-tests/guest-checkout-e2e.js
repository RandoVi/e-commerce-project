import http from 'k6/http';
import { check, group, sleep } from 'k6';
import { Trend, Rate, Counter } from 'k6/metrics';

/**
 * Guest Checkout E2E Load Test
 *
 * Tests the critical guest user flow:
 * 1. Browse products (search/list)
 * 2. View product details
 * 3. Add items to cart
 * 4. Proceed to checkout
 * 5. Enter shipping address
 * 6. Process payment with Stripe
 *
 * Metrics tracked:
 * - Response times for each step
 * - Checkout success rate
 * - Cart operation success
 * - Payment processing time
 */

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

// Custom metrics
const checkoutDuration = new Trend('checkout_duration_ms');
const checkoutSuccess = new Rate('checkout_success');
const cartAddSuccess = new Rate('cart_add_success');
const paymentSuccess = new Rate('payment_success');
const guestCheckoutCounter = new Counter('guest_checkouts_attempted');

function parseJsonBody(response) {
  try {
    return JSON.parse(response.body);
  } catch (e) {
    return null;
  }
}

export function setup() {
  const response = http.get(`${BASE_URL}/api/products?page=0&size=5`);

  if (response.status !== 200) {
    throw new Error(`Guest checkout preflight failed: /api/products returned ${response.status}`);
  }

  const payload = parseJsonBody(response);
  const products = Array.isArray(payload) ? payload : (payload && Array.isArray(payload.content) ? payload.content : []);

  if (!products.length) {
    throw new Error('Guest checkout preflight failed: no products available for checkout');
  }

  const selectedProductId = products[0] && products[0].id ? products[0].id : null;

  if (!selectedProductId) {
    throw new Error('Guest checkout preflight failed: first product has no id');
  }

  return { selectedProductId: selectedProductId };
}

export const options = {
  stages: [
    { duration: '30s', target: 10 },   // Ramp up to 10 users
    { duration: '1m', target: 25 },    // Ramp to 25 users
    { duration: '2m', target: 50 },    // Steady at 50 users
    { duration: '1m', target: 75 },    // Ramp to 75 users
    { duration: '2m', target: 100 },   // Peak at 100 concurrent users
    { duration: '1m', target: 50 },    // Ramp down
    { duration: '30s', target: 0 },    // Cool down
  ],
  thresholds: {
    'http_req_duration': ['p(95)<5000', 'p(99)<8000'], // 95th percentile < 5s, 99th < 8s
    'http_req_failed': ['rate<0.01'],                    // Less than 1% failure rate
    'checkout_success': ['rate>0.95'],                   // 95% checkout completion
    'cart_add_success': ['rate>0.98'],                   // 98% successful cart adds
    'payment_success': ['rate>0.90'],                    // 90% successful payments
  },
  summaryTrendStats: ['avg', 'min', 'med', 'max', 'p(90)', 'p(95)', 'p(99)'],
};

export default function (data) {
  guestCheckoutCounter.add(1);

  let products = [];
  let selectedProductId = data && data.selectedProductId ? data.selectedProductId : null;
  let cartId = null;
  let paymentIntentId = null;

  // ===== STEP 1: Browse Products =====
  group('Product Discovery', () => {
    let res = http.get(`${BASE_URL}/api/products`);
    check(res, {
      'products list 200': (r) => r.status === 200,
      'products list has content': (r) => r.body.length > 0,
    });

    if (res.status === 200) {
      try {
        const parsed = JSON.parse(res.body);
        products = Array.isArray(parsed) ? parsed : (parsed && parsed.content ? parsed.content : []);
        if (!selectedProductId && products.length > 0) {
          selectedProductId = products[Math.floor(Math.random() * Math.min(5, products.length))].id;
        }
      } catch (e) {
        console.error('Failed to parse products:', e);
      }
    }

    sleep(Math.random() * 1 + 0.5); // Simulate browsing
  });

  if (!selectedProductId) {
    console.warn('No product selected, skipping checkout');
    return;
  }

  // ===== STEP 2: View Product Details =====
  group('Product Details', () => {
    let res = http.get(`${BASE_URL}/api/products/${selectedProductId}`);
    check(res, {
      'product detail 200': (r) => r.status === 200,
      'product has price': (r) => r.body.includes('price'),
    });

    sleep(Math.random() * 2 + 1); // Simulate reading details
  });

  // ===== STEP 3: Add to Cart (Multiple Items) =====
  group('Add to Cart', () => {
    const quantity = Math.floor(Math.random() * 3) + 1; // 1-3 items

    let res = http.post(
      `${BASE_URL}/api/cart/items`,
      JSON.stringify({
        productId: selectedProductId,
        quantity: quantity,
      }),
      { headers: { 'Content-Type': 'application/json' } }
    );

    const success = res.status === 200 || res.status === 201;
    cartAddSuccess.add(success);
    check(res, {
      'add to cart 200/201': (r) => r.status === 200 || r.status === 201,
      'cart response valid': (r) => r.body.length > 0,
    });

    sleep(0.5);
  });

  // ===== STEP 4: Get Cart & Validate =====
  group('View Cart', () => {
    let res = http.get(`${BASE_URL}/api/cart`);
    check(res, {
      'cart get 200': (r) => r.status === 200,
      'cart has items': (r) => r.body.includes('items'),
    });

    if (res.status === 200) {
      try {
        const cart = JSON.parse(res.body);
        cartId = cart.id || null;
      } catch (e) {
        console.error('Failed to parse cart:', e);
      }
    }

    sleep(0.5);
  });

  if (!cartId) {
    checkoutSuccess.add(false);
    return;
  }

  // ===== STEP 5: Initiate Checkout =====
  group('Checkout Initiation', () => {
    const checkoutStart = new Date();

    // Generate unique guest email for each VU
    const guestEmail = `guest_${Date.now()}_${Math.floor(Math.random() * 100000)}@example.com`;

    const shippingAddress = {
      firstName: 'Guest',
      lastName: 'User',
      addressLine1: '123 Main Street',
      addressLine2: 'Unit 1',
      city: 'Test City',
      state: 'TS',
      postalCode: '12345',
      country: 'US',
      phone: '555-0123',
    };

    let res = http.post(
      `${BASE_URL}/api/orders/checkout`,
      JSON.stringify({
        guestEmail,
        cartId,
        shippingAddress: shippingAddress,
        sameAsShipping: true,
      }),
      { headers: { 'Content-Type': 'application/json' } }
    );

    check(res, {
      'checkout init 200/201': (r) => r.status === 200 || r.status === 201,
      'checkout response valid': (r) => r.body.length > 0,
    });

    if (res.status === 200 || res.status === 201) {
      try {
        const checkout = JSON.parse(res.body);
        paymentIntentId = checkout.paymentIntentId || checkout.payment_intent_id || null;
      } catch (e) {
        console.error('Failed to parse checkout response:', e);
      }
    }

    const checkoutEnd = new Date();
    checkoutDuration.add(checkoutEnd - checkoutStart);

    sleep(0.5);
  });

  // ===== STEP 6: Confirm Payment =====
  if (paymentIntentId) {
    group('Payment Confirmation', () => {
      const paymentStart = new Date();

      let res = http.post(`${BASE_URL}/api/orders/confirm-payment?paymentIntentId=${encodeURIComponent(paymentIntentId)}`);

      const success = res.status === 200 || res.status === 201;
      paymentSuccess.add(success);
      checkoutSuccess.add(success);

      check(res, {
        'payment confirm 200/201': (r) => r.status === 200 || r.status === 201,
        'order number received': (r) => r.body.includes('orderNumber') || r.body.includes('order_number'),
      });

      const paymentEnd = new Date();
      checkoutDuration.add(paymentEnd - paymentStart);

      sleep(0.5);
    });
  } else {
    paymentSuccess.add(false);
    checkoutSuccess.add(false);
  }

  // Random think time between iterations
  sleep(Math.random() * 2 + 1);
}

/**
 * Summary report with key metrics
 */
export function handleSummary(data) {
  const metrics = data.metrics;
  const metricRate = (name) => {
    const metric = metrics[name];
    return metric && metric.values && typeof metric.values.rate === 'number' ? metric.values.rate : 0;
  };
  const metricValue = (name, key) => {
    const metric = metrics[name];
    return metric && metric.values && typeof metric.values[key] === 'number' ? metric.values[key] : 0;
  };

  const checkoutSuccessRate = metricRate('checkout_success') * 100;
  const cartSuccessRate = metricRate('cart_add_success') * 100;
  const paymentSuccessRate = metricRate('payment_success') * 100;
  const p95ResponseTime = metricValue('http_req_duration', 'p(95)');
  const p99ResponseTime = metricValue('http_req_duration', 'p(99)');
  const failureRate = metricRate('http_req_failed') * 100;

  let summary = '\n';
  summary += '╔════════════════════════════════════════════════════════════════╗\n';
  summary += '║           GUEST CHECKOUT E2E LOAD TEST REPORT                  ║\n';
  summary += '╚════════════════════════════════════════════════════════════════╝\n\n';

  summary += '📊 CRITICAL METRICS:\n';
  summary += `  Checkout Success Rate: ${checkoutSuccessRate.toFixed(2)}%\n`;
  summary += `  Cart Addition Success: ${cartSuccessRate.toFixed(2)}%\n`;
  summary += `  Payment Success Rate:  ${paymentSuccessRate.toFixed(2)}%\n`;
  summary += `  HTTP Request Failure:  ${failureRate.toFixed(2)}%\n\n`;

  summary += '⏱️  RESPONSE TIME ANALYSIS:\n';
  summary += `  p(95) Response Time:   ${p95ResponseTime.toFixed(0)}ms\n`;
  summary += `  p(99) Response Time:   ${p99ResponseTime.toFixed(0)}ms\n`;
  summary += `  5000ms Threshold:      ${p95ResponseTime > 5000 ? '❌ EXCEEDED' : '✅ PASSED'}\n\n`;

  summary += '📈 THROUGHPUT:\n';
  summary += `  Total Requests:        ${metricValue('http_reqs', 'count')}\n`;
  summary += `  Requests/Second:       ${metricRate('http_reqs').toFixed(2)}\n`;
  summary += `  Guest Checkouts:       ${metricValue('guest_checkouts_attempted', 'value')}\n\n`;

  // Threshold violations
  const violations = [];
  if (checkoutSuccessRate < 95) violations.push(`❌ Checkout success ${checkoutSuccessRate.toFixed(2)}% < 95%`);
  if (cartSuccessRate < 98) violations.push(`❌ Cart success ${cartSuccessRate.toFixed(2)}% < 98%`);
  if (paymentSuccessRate < 90) violations.push(`❌ Payment success ${paymentSuccessRate.toFixed(2)}% < 90%`);
  if (p95ResponseTime > 5000) violations.push(`❌ p95 ${p95ResponseTime.toFixed(0)}ms > 5000ms`);
  if (failureRate > 1) violations.push(`❌ Failure rate ${failureRate.toFixed(2)}% > 1%`);

  if (violations.length === 0) {
    summary += '✅ ALL THRESHOLDS PASSED!\n';
  } else {
    summary += '⚠️  THRESHOLD VIOLATIONS:\n';
    violations.forEach(v => summary += `   ${v}\n`);
  }

  summary += '\n╔════════════════════════════════════════════════════════════════╗\n\n';

  return {
    'stdout': summary,
  };
}
