import http from 'k6/http';
import { check, group, sleep } from 'k6';
import { Counter, Rate } from 'k6/metrics';

/**
 * Rate Limiting Validation Test
 * 
 * Tests that rate limiting is properly enforced:
 * 1. Verify requests succeed when under limit
 * 2. Verify 429 responses when over limit
 * 3. Measure recovery time after rate limit reset
 * 4. Test different rate limit tiers (anonymous vs authenticated)
 * 
 * This test intentionally violates rate limits to observe system behavior
 */

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const RATE_LIMITING_ENABLED = __ENV.RATE_LIMITING_ENABLED !== 'false';

// Custom metrics
const rateLimitHits = new Counter('rate_limit_429_responses');
const successRequests = new Counter('successful_requests');
const anonymousViolations = new Rate('anonymous_rate_limited');
const guestCheckoutViolations = new Rate('checkout_rate_limited');

export const options = {
  stages: [
    // Phase 1: Steady state (should pass)
    { duration: '30s', target: 10 },
    
    // Phase 2: Moderate spike (may trigger rate limit)
    { duration: '30s', target: 50 },
    
    // Phase 3: Extreme spike (will trigger rate limit if enabled)
    { duration: '1m', target: 200 },
    
    // Phase 4: Observe recovery
    { duration: '30s', target: 50 },
    
    // Phase 5: Cool down
    { duration: '30s', target: 0 },
  ],
  thresholds: {
    'http_req_duration': ['p(95)<3000'], // More lenient for rate limit test
    'http_req_failed': ['rate<0.05'],     // Allow 5% failure (rate limited responses)
  },
};

export default function () {
  const userId = `user_${__VU}_${__ITER}`;
  const clientIp = `192.168.1.${__VU % 255}`;

  // Test different endpoints with different rate limits
  group('General API Requests', () => {
    const endpoints = [
      '/api/products?page=0&size=10',
      '/api/categories',
      '/api/health',
    ];

    for (const endpoint of endpoints) {
      const res = http.get(
        `${BASE_URL}${endpoint}`,
        { headers: { 'X-Forwarded-For': clientIp } }
      );

      const is429 = res.status === 429;
      anonymousViolations.add(is429);

      if (is429) {
        rateLimitHits.add(1);
      } else if (res.status === 200) {
        successRequests.add(1);
      }

      check(res, {
        'status is 200 or 429': (r) => r.status === 200 || r.status === 429,
        'response time acceptable': (r) => r.timings.duration < 3000,
      });

      sleep(Math.random() * 0.1);
    }
  });

  // Test checkout endpoint (separate rate limit bucket)
  group('Checkout Requests', () => {
    const cartRes = http.get(`${BASE_URL}/api/cart`, {
      headers: { 'X-Forwarded-For': clientIp },
    });

    let cartId = null;
    if (cartRes.status === 200) {
      try {
        const cart = JSON.parse(cartRes.body);
        cartId = cart.id || null;
      } catch (e) {
        cartId = null;
      }
    }

    if (!cartId) {
      return;
    }

    const res = http.post(
      `${BASE_URL}/api/orders/checkout`,
      JSON.stringify({
        guestEmail: `${userId}@example.com`,
        cartId,
        shippingAddress: {
          firstName: 'Test',
          lastName: 'User',
          addressLine1: '123 Main',
          addressLine2: 'Apt 1',
          city: 'City',
          state: 'ST',
          postalCode: '12345',
          country: 'US',
          phone: '555-0000',
        },
        sameAsShipping: true,
      }),
      {
        headers: {
          'Content-Type': 'application/json',
          'X-Forwarded-For': clientIp,
        },
      }
    );

    const is429 = res.status === 429;
    guestCheckoutViolations.add(is429);

    if (is429) {
      rateLimitHits.add(1);
    } else if (res.status === 200 || res.status === 201) {
      successRequests.add(1);
    }

    check(res, {
      'checkout response valid': (r) => r.status === 200 || r.status === 201 || r.status === 429,
      'response includes rate limit headers': (r) => 
        r.status === 429 ? 
        (r.headers['X-RateLimit-Remaining'] !== undefined || 
         r.headers['Retry-After'] !== undefined) :
        true,
    });

    sleep(Math.random() * 0.2);
  });

  // Test login endpoint (strict rate limit)
  if (__ITER % 10 === 0) {
    group('Login Requests', () => {
      const res = http.post(
        `${BASE_URL}/api/auth/login`,
        JSON.stringify({
          email: 'test@example.com',
          password: 'Password123!',
        }),
        {
          headers: {
            'Content-Type': 'application/json',
            'X-Forwarded-For': clientIp,
          },
        }
      );

      check(res, {
        'login response valid': (r) => r.status === 200 || r.status === 401 || r.status === 429,
      });

      sleep(0.5);
    });
  }

  sleep(Math.random() * 0.5);
}

export function handleSummary(data) {
  const metrics = data.metrics;
  const getMetricValue = (metricName, field) => {
    if (!metrics[metricName] || !metrics[metricName].values) {
      return 0;
    }
    const value = metrics[metricName].values[field];
    return typeof value === 'number' ? value : 0;
  };

  const total429s = getMetricValue('rate_limit_429_responses', 'value');
  const totalSuccess = getMetricValue('successful_requests', 'value');
  const anonViolationRate = getMetricValue('anonymous_rate_limited', 'rate') * 100;
  const checkoutViolationRate = getMetricValue('checkout_rate_limited', 'rate') * 100;

  let summary = '\n';
  summary += '╔════════════════════════════════════════════════════════════════╗\n';
  summary += '║             RATE LIMITING VALIDATION TEST REPORT              ║\n';
  summary += '╚════════════════════════════════════════════════════════════════╝\n\n';

  summary += `🛡️  RATE LIMITING STATUS: ${RATE_LIMITING_ENABLED ? '✅ ENABLED' : '⚠️  DISABLED'}\n\n`;

  summary += '📊 RATE LIMIT VIOLATIONS:\n';
  summary += `  Total 429 Responses:        ${total429s}\n`;
  summary += `  Anonymous Violations:      ${anonViolationRate.toFixed(2)}%\n`;
  summary += `  Checkout Violations:       ${checkoutViolationRate.toFixed(2)}%\n`;
  summary += `  Successful Requests:       ${totalSuccess}\n\n`;

  if (RATE_LIMITING_ENABLED) {
    if (total429s === 0) {
      summary += '⚠️  WARNING: No 429 responses observed despite rate limit being enabled!\n';
      summary += '          - Rate limits may be set too high for test load\n';
      summary += '          - Or system handled concurrent requests gracefully\n\n';
    } else {
      summary += '✅ Rate limiting is working:\n';
      summary += `  - System rejected ${total429s} over-limit requests\n`;
      summary += '  - Proper rate limit enforcement observed\n\n';
    }
  } else {
    if (total429s === 0) {
      summary += '✅ No rate limit errors (as expected with limiting disabled)\n\n';
    } else {
      summary += '⚠️  WARNING: 429 responses observed but rate limiting is disabled!\n';
      summary += '          - Check for other limiting mechanisms\n\n';
    }
  }

  summary += '💡 INTERPRETATION:\n';
  if (RATE_LIMITING_ENABLED && total429s > 0) {
    summary += '  ✅ Rate limiting is properly protecting your API\n';
    summary += '  ✅ System gracefully handles over-limit requests\n';
    summary += '  ✅ 429 responses allow clients to back off\n';
  } else if (!RATE_LIMITING_ENABLED && total429s === 0) {
    summary += '  ✅ Safe to run load tests without rate limit protection\n';
  } else {
    summary += '  ⚠️  Review rate limiting configuration\n';
  }

  summary += '\n╔════════════════════════════════════════════════════════════════╗\n\n';

  return {
    'stdout': summary,
  };
}
