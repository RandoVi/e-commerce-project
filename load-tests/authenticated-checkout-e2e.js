import http from 'k6/http';
import { check, group, sleep } from 'k6';
import { Counter, Rate, Trend } from 'k6/metrics';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const AUTH_EMAIL = __ENV.AUTH_EMAIL || '';
const AUTH_PASSWORD = __ENV.AUTH_PASSWORD || '';

const authCheckoutAttempted = new Counter('auth_checkout_attempted');
const authLoginSuccess = new Rate('auth_login_success');
const authCheckoutSuccess = new Rate('auth_checkout_success');
const authPaymentSuccess = new Rate('auth_payment_success');
const authCheckoutDuration = new Trend('auth_checkout_duration_ms');

export const options = {
  stages: [
    { duration: '20s', target: 5 },
    { duration: '40s', target: 15 },
    { duration: '1m', target: 30 },
    { duration: '30s', target: 10 },
    { duration: '20s', target: 0 },
  ],
  thresholds: {
    http_req_duration: ['p(95)<5000'],
    http_req_failed: ['rate<0.02'],
    auth_login_success: ['rate>0.95'],
    auth_checkout_success: ['rate>0.90'],
    auth_payment_success: ['rate>0.85'],
  },
};

function parseJsonBody(response) {
  try {
    return JSON.parse(response.body);
  } catch (e) {
    return null;
  }
}

export function setup() {
  if (!AUTH_EMAIL || !AUTH_PASSWORD) {
    throw new Error('Authenticated checkout preflight failed: AUTH_EMAIL and AUTH_PASSWORD are required');
  }

  const loginRes = http.post(
    `${BASE_URL}/api/auth/login`,
    JSON.stringify({ email: AUTH_EMAIL, password: AUTH_PASSWORD }),
    { headers: { 'Content-Type': 'application/json' } }
  );

  if (loginRes.status !== 200) {
    throw new Error(`Authenticated checkout preflight failed: login returned ${loginRes.status}`);
  }

  const productsRes = http.get(`${BASE_URL}/api/products?page=0&size=5`);
  if (productsRes.status !== 200) {
    throw new Error(`Authenticated checkout preflight failed: /api/products returned ${productsRes.status}`);
  }

  const productsPayload = parseJsonBody(productsRes);
  const products = Array.isArray(productsPayload)
    ? productsPayload
    : (productsPayload && Array.isArray(productsPayload.content) ? productsPayload.content : []);

  if (!products.length) {
    throw new Error('Authenticated checkout preflight failed: no products available for checkout');
  }

  const firstProduct = products[0];
  return { selectedProductId: firstProduct && firstProduct.id ? firstProduct.id : null };
}

export default function (data) {
  authCheckoutAttempted.add(1);

  if (!AUTH_EMAIL || !AUTH_PASSWORD) {
    authLoginSuccess.add(false);
    authCheckoutSuccess.add(false);
    authPaymentSuccess.add(false);
    return;
  }

  let selectedProductId = data && data.selectedProductId ? data.selectedProductId : null;
  let cartId = null;
  let paymentIntentId = null;

  group('Authenticate User', () => {
    const loginRes = http.post(
      `${BASE_URL}/api/auth/login`,
      JSON.stringify({ email: AUTH_EMAIL, password: AUTH_PASSWORD }),
      { headers: { 'Content-Type': 'application/json' } }
    );

    const loginOk = loginRes.status === 200;
    authLoginSuccess.add(loginOk);
    check(loginRes, {
      'auth login 200': (r) => r.status === 200,
    });
  });

  group('Browse and Add To Cart', () => {
    const productsRes = http.get(`${BASE_URL}/api/products`);
    check(productsRes, {
      'products 200': (r) => r.status === 200,
    });

    const productsPayload = parseJsonBody(productsRes);
    const products = Array.isArray(productsPayload)
      ? productsPayload
      : (productsPayload && Array.isArray(productsPayload.content) ? productsPayload.content : []);

    if (!selectedProductId && products.length > 0) {
      selectedProductId = products[Math.floor(Math.random() * Math.min(products.length, 5))].id;
    }

    if (!selectedProductId) {
      return;
    }

    const addRes = http.post(
      `${BASE_URL}/api/cart/items`,
      JSON.stringify({ productId: selectedProductId, quantity: 1 }),
      { headers: { 'Content-Type': 'application/json' } }
    );

    check(addRes, {
      'auth add-to-cart 200/201': (r) => r.status === 200 || r.status === 201,
    });

    const cartRes = http.get(`${BASE_URL}/api/cart`);
    check(cartRes, {
      'auth cart 200': (r) => r.status === 200,
    });

    const cart = parseJsonBody(cartRes);
    cartId = cart && cart.id ? cart.id : null;
  });

  if (!cartId) {
    authCheckoutSuccess.add(false);
    authPaymentSuccess.add(false);
    return;
  }

  group('Authenticated Checkout', () => {
    const started = Date.now();

    const checkoutRes = http.post(
      `${BASE_URL}/api/orders/checkout`,
      JSON.stringify({
        guestEmail: AUTH_EMAIL,
        cartId,
        shippingAddress: {
          firstName: 'Auth',
          lastName: 'User',
          addressLine1: '500 Auth Street',
          addressLine2: 'Suite 2',
          city: 'LoadCity',
          state: 'LT',
          postalCode: '54321',
          country: 'US',
          phone: '555-0139',
        },
        sameAsShipping: true,
      }),
      { headers: { 'Content-Type': 'application/json' } }
    );

    const checkoutOk = checkoutRes.status === 200 || checkoutRes.status === 201;
    authCheckoutSuccess.add(checkoutOk);
    check(checkoutRes, {
      'auth checkout 200/201': (r) => r.status === 200 || r.status === 201,
    });

    const checkoutPayload = parseJsonBody(checkoutRes);
    paymentIntentId = checkoutPayload && checkoutPayload.paymentIntentId ? checkoutPayload.paymentIntentId : null;

    if (paymentIntentId) {
      const confirmRes = http.post(`${BASE_URL}/api/orders/confirm-payment?paymentIntentId=${encodeURIComponent(paymentIntentId)}`);
      const paymentOk = confirmRes.status === 200 || confirmRes.status === 201;
      authPaymentSuccess.add(paymentOk);
      check(confirmRes, {
        'auth payment confirm 200/201': (r) => r.status === 200 || r.status === 201,
      });
    } else {
      authPaymentSuccess.add(false);
    }

    authCheckoutDuration.add(Date.now() - started);
  });

  group('Verify Auth Order Access', () => {
    const myOrdersRes = http.get(`${BASE_URL}/api/orders/my-orders`);
    check(myOrdersRes, {
      'my-orders reachable': (r) => r.status === 200,
    });

    http.post(`${BASE_URL}/api/auth/logout`);
  });

  sleep(Math.random() + 0.2);
}
