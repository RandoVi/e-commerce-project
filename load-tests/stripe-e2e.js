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

    // 1) Pick a product
    // Use a known product id to avoid relying on the /api/products list
    const productId = 1;
    console.log('Using product id:', productId);

    // 2) Create guest cart by adding item (capture cookie)
    console.log('Adding to guest cart...');
    let res;
    res = await fetch(BASE + '/api/cart/items', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ productId: productId, quantity: 1 })
    });
    const setCookie = res.headers.get('set-cookie') || res.headers.get('Set-Cookie');
    const bodyText = await res.text();
    let cartJson = null;
    try { cartJson = JSON.parse(bodyText); } catch(e) {}
    if (res.status !== 200) {
        console.error('Failed to add to cart', res.status, bodyText);
        process.exit(2);
    }
    const cartId = cartJson?.id;
    if (!cartId) {
        console.error('No cart id returned', cartJson);
        process.exit(2);
    }
    // Extract cookie value
    let cookieHeader = '';
    if (setCookie) {
        // server returns Set-Cookie header with cart_session
        const m = setCookie.match(/cart_session=([^;]+);?/);
        if (m) cookieHeader = `cart_session=${m[1]}`;
    }
    console.log('Cart created id=', cartId, 'cookie=', cookieHeader);

    // 3) Checkout
    const shippingAddress = {
        firstName: 'Test', lastName: 'User', addressLine1: '123 Test St', addressLine2: '',
        city: 'Testville', state: 'TS', postalCode: '12345', country: 'US', phone: '555-1234'
    };

    const checkoutReq = {
        guestEmail: 'test+e2e@example.com',
        cartId: cartId,
        shippingAddress,
        sameAsShipping: true
    };

    console.log('Initiating checkout...');
    res = await fetch(BASE + '/api/orders/checkout', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', ...(cookieHeader ? { 'Cookie': cookieHeader } : {}) },
        body: JSON.stringify(checkoutReq)
    });
    const checkoutText = await res.text();
    let checkoutJson = null;
    try { checkoutJson = JSON.parse(checkoutText); } catch(e) {}
    if (res.status !== 200) {
        console.error('Checkout failed', res.status, checkoutText);
        process.exit(2);
    }

    const paymentIntentId = checkoutJson?.paymentIntentId;
    const order = checkoutJson?.order;
    console.log('Checkout created orderNumber=', order?.orderNumber, 'paymentIntentId=', paymentIntentId);
    if (!paymentIntentId) {
        console.error('No paymentIntentId returned');
        process.exit(2);
    }

    // 4) Simulate client confirm -> call confirm-payment
    console.log('Calling confirm-payment to move order to PROCESSING...');
    res = await fetch(BASE + `/api/orders/confirm-payment?paymentIntentId=${encodeURIComponent(paymentIntentId)}`, {
        method: 'POST'
    });
    const confirmText = await res.text();
    let confirmJson = null;
    try { confirmJson = JSON.parse(confirmText); } catch(e) {}
    if (res.status !== 200) {
        console.error('Confirm payment failed', res.status, confirmText);
        process.exit(2);
    }
    console.log('Order after confirm:', confirmJson?.status);
    if (confirmJson?.status !== 'PROCESSING') {
        console.error('Expected status PROCESSING after confirm, got', confirmJson?.status);
        process.exit(2);
    }

    // 5) Send a payment_failed webhook (simulate decline)
    console.log('Sending payment_failed webhook...');
    const failedEvent = makeEvent('payment_intent.payment_failed', { id: paymentIntentId, status: 'requires_payment_method', last_payment_error: { decline_code: 'insufficient_funds', message: 'Your card has insufficient funds.' } });
    const failedPayload = JSON.stringify(failedEvent);
    const failedSig = stripeSignatureHeader(failedPayload);

    const webhookPath = process.env.USE_TEST_WEBHOOK === '1' ? '/api/test/webhooks/stripe' : '/api/webhooks/stripe';
    res = await fetch(BASE + webhookPath, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', 'Stripe-Signature': failedSig },
        body: failedPayload
    });
    const failedRespText = await res.text();
    console.log('Webhook response status=', res.status, 'body=', failedRespText);
    if (res.status !== 200) {
        console.error('Webhook post failed', res.status, failedRespText);
        process.exit(2);
    }

    // Wait briefly for async processing
    await setTimeout(500);

    // 6) Fetch order details - expect FAILED
    console.log('Fetching order details after failed webhook...');
    res = await http(`/api/orders/details?paymentIntentId=${encodeURIComponent(paymentIntentId)}`);
    if (res.status !== 200) {
        console.error('Failed to fetch order after failed webhook', res.status, res.bodyText);
        process.exit(2);
    }
    console.log('Order status after failure webhook =', res.body?.status || res.bodyText);
    if (res.body?.status !== 'FAILED') {
        console.error('Expected order to be FAILED after payment_failed webhook');
        process.exit(2);
    }

    console.log('Payment failed flow verified. Now testing successful flow.');

    // 7) New guest cart + checkout for same product
    res = await fetch(BASE + '/api/cart/items', {
        method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ productId: productId, quantity: 1 })
    });
    const setCookie2 = res.headers.get('set-cookie') || res.headers.get('Set-Cookie');
    const body2 = await res.text();
    let cart2 = null; try { cart2 = JSON.parse(body2); } catch(e) {}
    const cartId2 = cart2?.id;
    let cookieHeader2 = '';
    if (setCookie2) {
        const m = setCookie2.match(/cart_session=([^;]+);?/);
        if (m) cookieHeader2 = `cart_session=${m[1]}`;
    }

    res = await fetch(BASE + '/api/orders/checkout', {
        method: 'POST', headers: { 'Content-Type': 'application/json', ...(cookieHeader2 ? { 'Cookie': cookieHeader2 } : {}) }, body: JSON.stringify(checkoutReq)
    });
    const checkoutText2 = await res.text();
    let checkoutJson2 = null; try { checkoutJson2 = JSON.parse(checkoutText2); } catch(e) {}
    const pi2 = checkoutJson2?.paymentIntentId;
    console.log('Second checkout paymentIntentId=', pi2);

    // Confirm to PROCESSING
    res = await fetch(BASE + `/api/orders/confirm-payment?paymentIntentId=${encodeURIComponent(pi2)}`, { method: 'POST' });
    const confirmText2 = await res.text(); let conf2 = null; try { conf2 = JSON.parse(confirmText2); } catch(e) {}
    if (conf2?.status !== 'PROCESSING') { console.error('Second confirm did not yield PROCESSING', conf2); process.exit(2); }

    // 8) Send succeeded webhook
    const successEvent = makeEvent('payment_intent.succeeded', { id: pi2, status: 'succeeded' });
    const successPayload = JSON.stringify(successEvent);
    const successSig = stripeSignatureHeader(successPayload);

    res = await fetch(BASE + webhookPath, { method: 'POST', headers: { 'Content-Type': 'application/json', 'Stripe-Signature': successSig }, body: successPayload });
    const successText = await res.text();
    if (res.status !== 200) { console.error('Succeeded webhook post failed', res.status, successText); process.exit(2); }

    await setTimeout(500);

    // Fetch order details - expect PAID
    res = await http(`/api/orders/details?paymentIntentId=${encodeURIComponent(pi2)}`);
    if (res.status !== 200) { console.error('Failed to fetch order after success webhook', res.status, res.bodyText); process.exit(2); }
    console.log('Order status after succeeded webhook =', res.body?.status || res.bodyText);
    if (res.body?.status !== 'PAID') {
        console.error('Expected order to be PAID after succeeded webhook, got', res.body?.status);
        process.exit(2);
    }

    console.log('Stripe E2E flow (failed and succeeded webhooks) verified successfully.');
}

run().catch(err => { console.error(err); process.exit(2); });
