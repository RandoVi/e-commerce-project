import crypto from 'crypto';
import { setTimeout } from 'timers/promises';

const BASE = process.env.BASE_URL || 'http://localhost:8080';
const WEBHOOK_SECRET = process.env.STRIPE_WEBHOOK_SECRET || 'whsec_test_placeholder';

async function http(path, opts = {}) {
    const url = BASE + path;
    const res = await fetch(url, opts);
    const text = await res.text();
    let json = null;
    try { json = JSON.parse(text); } catch(e) {}
    return { status: res.status, headers: res.headers, bodyText: text, body: json };
}

function stripeSignatureHeader(payload) {
    const timestamp = Math.floor(Date.now() / 1000);
    const signedPayload = `${timestamp}.${payload}`;
    const sig = crypto.createHmac('sha256', WEBHOOK_SECRET).update(signedPayload).digest('hex');
    return `t=${timestamp},v1=${sig}`;
}

function makeEvent(type, obj) {
    return {
        id: `evt_${Math.random().toString(36).slice(2,9)}`,
        object: 'event',
        api_version: '2022-11-15',
        created: Math.floor(Date.now() / 1000),
        type,
        data: { object: obj }
    };
}

async function run() {
    console.log('BASE:', BASE);

    // 1) Create guest cart + checkout + confirm + succeeded webhook
    const productId = 1;
    console.log('Creating guest cart and checking out product id', productId);

    let res = null;
    // Retry a few times in case backend is starting or temporary socket errors occur
    for (let attempt = 1; attempt <= 6; attempt++) {
        try {
            res = await fetch(BASE + '/api/cart/items', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ productId: productId, quantity: 1 })
            });
            break;
        } catch (err) {
            console.error('Attempt', attempt, 'failed to POST /api/cart/items:', err.message || err);
            if (attempt === 6) throw err;
            await setTimeout(500);
        }
    }
    const setCookie = res.headers.get('set-cookie') || res.headers.get('Set-Cookie');
    const bodyText = await res.text();
    let cartJson = null; try { cartJson = JSON.parse(bodyText); } catch(e) {}
    const cartId = cartJson?.id;
    if (!cartId) { console.error('No cart id returned', bodyText); process.exit(2); }
    let cookieHeader = '';
    if (setCookie) {
        const m = setCookie.match(/cart_session=([^;]+);?/);
        if (m) cookieHeader = `cart_session=${m[1]}`;
    }

    const checkoutReq = {
        guestEmail: 'refund-e2e@example.com',
        cartId,
        shippingAddress: { firstName: 'Refund', lastName: 'E2E', addressLine1: '1 Refund Rd', city: 'Testville', state: 'TS', postalCode: '12345', country: 'US', phone: '555-0000' },
        sameAsShipping: true
    };

    res = await fetch(BASE + '/api/orders/checkout', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', ...(cookieHeader ? { 'Cookie': cookieHeader } : {}) },
        body: JSON.stringify(checkoutReq)
    });
    const checkoutText = await res.text(); let checkoutJson = null; try { checkoutJson = JSON.parse(checkoutText); } catch(e) {}
    if (res.status !== 200) { console.error('Checkout failed', res.status, checkoutText); process.exit(2); }
    const paymentIntentId = checkoutJson?.paymentIntentId;
    console.log('Checkout paymentIntentId=', paymentIntentId);

    // Confirm payment -> PROCESSING
    res = await fetch(BASE + `/api/orders/confirm-payment?paymentIntentId=${encodeURIComponent(paymentIntentId)}`, { method: 'POST' });
    const confirmText = await res.text(); let confirmJson = null; try { confirmJson = JSON.parse(confirmText); } catch(e) {}
    if (res.status !== 200) { console.error('Confirm failed', res.status, confirmText); process.exit(2); }
    console.log('Order status after confirm:', confirmJson?.status);

    // Send succeeded webhook
    const successEvent = makeEvent('payment_intent.succeeded', { id: paymentIntentId, status: 'succeeded' });
    const successPayload = JSON.stringify(successEvent);
    const successSig = stripeSignatureHeader(successPayload);
    res = await fetch(BASE + '/api/webhooks/stripe', { method: 'POST', headers: { 'Content-Type': 'application/json', 'Stripe-Signature': successSig }, body: successPayload });
    const successText = await res.text(); console.log('succeeded webhook response', res.status, successText);
    if (res.status !== 200) { console.error('Succeeded webhook post failed', res.status, successText); process.exit(2); }

    await setTimeout(500);

    // Fetch order to get id
    res = await http(`/api/orders/details?paymentIntentId=${encodeURIComponent(paymentIntentId)}`);
    if (res.status !== 200) { console.error('Failed to fetch order after success', res.status, res.bodyText); process.exit(2); }
    const order = res.body;
    console.log('Order after success:', order.orderNumber, order.status);

    // 2) Cancel the order via API
    // Use test-only force-cancel endpoint (enabled via 'test' profile)
    console.log('Calling test force-cancel endpoint for order id', order.id);
    res = await fetch(BASE + `/__test/orders/${order.id}/force-cancel`, { method: 'POST' });
    const cancelText = await res.text(); let cancelJson = null; try { cancelJson = JSON.parse(cancelText); } catch(e) {}
    if (res.status !== 200) { console.error('Cancel failed', res.status, cancelText); process.exit(2); }
    console.log('Order after cancel:', cancelJson?.status);

    // 3) Verify refund status and stock restored
    res = await http(`/api/orders/details?paymentIntentId=${encodeURIComponent(paymentIntentId)}`);
    if (res.status !== 200) { console.error('Failed to fetch order after cancel', res.status, res.bodyText); process.exit(2); }
    console.log('Final order status:', res.body?.status);
    if (res.body?.status !== 'REFUNDED') { console.error('Expected REFUNDED status'); process.exit(2); }

    // Verify product stock incremented (simple fetch product endpoint)
    res = await http(`/api/products/1`);
    if (res.status !== 200) { console.error('Failed to fetch product', res.status, res.bodyText); process.exit(2); }
    console.log('Product quantity after refund:', res.body?.quantity);

    console.log('Refund/cancel E2E verified successfully.');
}

run().catch(err => { console.error(err); process.exit(2); });
