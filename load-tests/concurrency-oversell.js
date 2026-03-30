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

async function attemptCheckout(instance) {
    try {
        // create cart and add item
            const productId = Number(process.env.PRODUCT_ID || 1);
            const addRes = await fetch(BASE + '/api/cart/items', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ productId: productId, quantity: 1 })
            });
        const setCookie = addRes.headers.get('set-cookie') || addRes.headers.get('Set-Cookie') || '';
        const bodyText = await addRes.text(); let cartJson = null; try { cartJson = JSON.parse(bodyText); } catch(e) {}
        const cartId = cartJson?.id;
        let cookieHeader = '';
        if (setCookie) {
            const m = setCookie.match(/cart_session=([^;]+);?/);
            if (m) cookieHeader = `cart_session=${m[1]}`;
        }

        // checkout
        const checkoutReq = {
            guestEmail: `concurrency+${instance}@example.com`,
            cartId,
            shippingAddress: { firstName: 'Concurrent', lastName: String(instance), addressLine1: '1 Test', city: 'X', state: 'X', postalCode: '00000', country: 'US', phone: '000' },
            sameAsShipping: true
        };
        const checkoutRes = await fetch(BASE + '/api/orders/checkout', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json', ...(cookieHeader ? { 'Cookie': cookieHeader } : {}) },
            body: JSON.stringify(checkoutReq)
        });
        if (checkoutRes.status !== 200) {
            return { instance, outcome: 'checkout_failed', status: checkoutRes.status, body: await checkoutRes.text() };
        }
        const checkoutJson = await checkoutRes.json();
        const paymentIntentId = checkoutJson?.paymentIntentId;

        // confirm -> PROCESSING
        const confirmRes = await fetch(BASE + `/api/orders/confirm-payment?paymentIntentId=${encodeURIComponent(paymentIntentId)}`, { method: 'POST' });
        if (confirmRes.status !== 200) {
            return { instance, outcome: 'confirm_failed', status: confirmRes.status, body: await confirmRes.text() };
        }

        // Immediately send succeeded webhook (simulate fast payment)
        const successEvent = makeEvent('payment_intent.succeeded', { id: paymentIntentId, status: 'succeeded' });
        const successPayload = JSON.stringify(successEvent);
        const successSig = stripeSignatureHeader(successPayload);
        const webhookRes = await fetch(BASE + '/api/webhooks/stripe', { method: 'POST', headers: { 'Content-Type': 'application/json', 'Stripe-Signature': successSig }, body: successPayload });
        const webhookText = await webhookRes.text();
        if (webhookRes.status !== 200) {
            return { instance, outcome: 'webhook_failed', status: webhookRes.status, body: webhookText };
        }

        // fetch order by paymentIntentId
        const orderRes = await http(`/api/orders/details?paymentIntentId=${encodeURIComponent(paymentIntentId)}`);
        if (orderRes.status !== 200) {
            return { instance, outcome: 'order_lookup_failed', status: orderRes.status, body: orderRes.bodyText };
        }
        const order = orderRes.body;
        return { instance, outcome: 'done', status: order.status, orderNumber: order.orderNumber };

    } catch (err) {
        return { instance, outcome: 'exception', error: err.message || String(err) };
    }
}

async function run() {
    console.log('BASE:', BASE);
    const concurrency = Number(process.env.CONCURRENCY || 12);
    const productId = Number(process.env.PRODUCT_ID || 1);
    console.log('Starting', concurrency, 'parallel checkout attempts for product id', productId);

    const tasks = Array.from({ length: concurrency }, (_, i) => attemptCheckout(i + 1));
    const results = await Promise.all(tasks);

    const summary = results.reduce((acc, r) => {
        const key = r.outcome + (r.status ? ':' + r.status : '');
        acc[key] = (acc[key] || 0) + 1;
        return acc;
    }, {});

    console.log('Results summary:', summary);
    console.log('Detailed results:');
    results.forEach(r => console.log(r));

    // fetch product quantity
    const prod = await http(`/api/products/${productId}`);
    console.log('Product after tests:', prod.status, prod.body);
}

run().catch(err => { console.error(err); process.exit(2); });
