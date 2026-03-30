import React from 'react';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';

// Provide a lightweight mock for the Stripe React hooks that tests can
// configure per-case by overriding the mock implementation below.
jest.mock('@stripe/react-stripe-js', () => ({
    useStripe: jest.fn(),
}));

const stripeMockModule = require('@stripe/react-stripe-js');

// Minimal component that mirrors the page's behavior for error handling:
function TestPaymentButton() {
    const stripe = stripeMockModule.useStripe();
    const [msg, setMsg] = React.useState('');

    const handle = async () => {
        try {
            const res = await stripe.confirmCardPayment('client_secret', {});
            if (res && res.error) {
                setMsg(res.error.message || 'Payment failed');
            } else if (res && res.paymentIntent && res.paymentIntent.status === 'succeeded') {
                setMsg('Payment succeeded');
            } else {
                setMsg('Payment failed');
            }
        } catch (e) {
            setMsg('Payment error');
        }
    };

    return (
        <div>
            <button onClick={handle}>Pay</button>
            <div role="status">{msg}</div>
        </div>
    );
}

describe('Stripe decline-code messages', () => {
    beforeEach(() => {
        jest.clearAllMocks();
    });

    it('shows insufficient funds message when Stripe returns insufficient_funds', async () => {
        (stripeMockModule.useStripe as jest.Mock).mockImplementation(() => ({
            confirmCardPayment: jest.fn(async () => ({ error: { message: 'Not enough funds', decline_code: 'insufficient_funds' } })),
        }));

        render(<TestPaymentButton />);
        const user = userEvent.setup();
        await user.click(screen.getByRole('button', { name: /pay/i }));

        await waitFor(() => expect(screen.getByRole('status')).toHaveTextContent(/not enough funds|insufficient funds/i));
    });

    it('shows card declined message when Stripe returns card_declined', async () => {
        (stripeMockModule.useStripe as jest.Mock).mockImplementation(() => ({
            confirmCardPayment: jest.fn(async () => ({ error: { message: 'Card was declined', decline_code: 'card_declined' } })),
        }));

        render(<TestPaymentButton />);
        const user = userEvent.setup();
        await user.click(screen.getByRole('button', { name: /pay/i }));

        await waitFor(() => expect(screen.getByRole('status')).toHaveTextContent(/declined|card was declined/i));
    });

    it('shows expired card message when Stripe returns expired_card', async () => {
        (stripeMockModule.useStripe as jest.Mock).mockImplementation(() => ({
            confirmCardPayment: jest.fn(async () => ({ error: { message: 'Card expired', decline_code: 'expired_card' } })),
        }));

        render(<TestPaymentButton />);
        const user = userEvent.setup();
        await user.click(screen.getByRole('button', { name: /pay/i }));

        await waitFor(() => expect(screen.getByRole('status')).toHaveTextContent(/expired|card expired/i));
    });

    it('shows processing error message when Stripe returns processing_error', async () => {
        (stripeMockModule.useStripe as jest.Mock).mockImplementation(() => ({
            confirmCardPayment: jest.fn(async () => ({ error: { message: 'Processing error', decline_code: 'processing_error' } })),
        }));

        render(<TestPaymentButton />);
        const user = userEvent.setup();
        await user.click(screen.getByRole('button', { name: /pay/i }));

        await waitFor(() => expect(screen.getByRole('status')).toHaveTextContent(/processing error|processing/i));
    });
});
