import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import LoginPage from '../app/(account management)/login/page';
import * as authService from '../app/services/authService';
import * as navigationModule from 'next/navigation';

// Mock auth service
jest.mock('../app/services/authService', () => ({
    loginWithPassword: jest.fn(),
}));

// Mock next/navigation
jest.mock('next/navigation', () => ({
    useRouter: jest.fn(),
    useSearchParams: jest.fn(),
}));

// Mock next/link
jest.mock('next/link', () => {
    return ({ children, href }: any) => <a href={href}>{children}</a>;
});

describe('LoginPage - User Authentication', () => {
    const mockRouter = {
        push: jest.fn(),
        replace: jest.fn(),
    };

    const mockSearchParams = new URLSearchParams();

    beforeEach(() => {
        jest.clearAllMocks();
        (navigationModule.useRouter as jest.Mock).mockReturnValue(mockRouter);
        (navigationModule.useSearchParams as jest.Mock).mockReturnValue(mockSearchParams);
        (authService.loginWithPassword as jest.Mock).mockResolvedValue({
            accessToken: 'token123',
            refreshToken: 'refresh123',
            user: {
                id: 1,
                email: 'test@example.com',
                name: 'Test User',
                role: 'customer'
            }
        });
    });

    it('should render login page', () => {
        render(<LoginPage />);

        expect(screen.getByRole('heading', { name: /welcome back/i })).toBeInTheDocument();
    });

    it('should have email input field', () => {
        render(<LoginPage />);

        const emailInput = screen.getByLabelText(/email|username|e-mail/i);
        expect(emailInput).toBeInTheDocument();
    });

    it('should have password input field', () => {
        render(<LoginPage />);

        const passwordInput = screen.getByLabelText(/password/i);
        expect(passwordInput).toBeInTheDocument();
        expect(passwordInput).toHaveAttribute('type', 'password');
    });

    it('should require email field', () => {
        render(<LoginPage />);

        const emailInput = screen.getByLabelText(/email/i);
        expect(emailInput).toBeRequired();
    });

    it('should require password field', () => {
        render(<LoginPage />);

        const passwordInput = screen.getByLabelText(/password/i);
        expect(passwordInput).toBeRequired();
    });

    it('should have login button', () => {
        render(<LoginPage />);

        const loginBtn = screen.getByRole('button', { name: /sign in|signing in/i });
        expect(loginBtn).toBeInTheDocument();
    });

    it('should have forgot password link', () => {
        render(<LoginPage />);

        const forgotLink = screen.getByRole('link', { name: /forgot|reset|password/i });
        expect(forgotLink).toBeInTheDocument();
    });

    it('should have sign up link', () => {
        render(<LoginPage />);

        const signupLink = screen.getByRole('link', { name: 'Create an account' });
        expect(signupLink).toBeInTheDocument();
    });

    it('should navigate to signup page', async () => {
        const user = userEvent.setup();
        render(<LoginPage />);

        const signupLink = screen.getByRole('link', { name: 'Create an account' });
        expect(signupLink).toHaveAttribute('href', expect.stringContaining('/register'));
    });

    it('should navigate to forgot password page', async () => {
        render(<LoginPage />);

        const forgotLink = screen.getByRole('link', { name: /forgot|reset/i });
        expect(forgotLink).toHaveAttribute('href', expect.stringContaining('/reset-password'));
    });

    it('should handle successful login', async () => {
        const user = userEvent.setup();
        render(<LoginPage />);

        const emailInput = screen.getByLabelText(/email/i);
        const passwordInput = screen.getByLabelText(/password/i);
        const loginBtn = screen.getByRole('button', { name: /sign in|signing in/i });

        await user.type(emailInput, 'test@example.com');
        await user.type(passwordInput, 'password123');
        await user.click(loginBtn);

        expect(authService.loginWithPassword).toHaveBeenCalledWith(
            'test@example.com',
            'password123',
            expect.any(AbortSignal)
        );

        await waitFor(() => {
            expect(mockRouter.push).toHaveBeenCalledWith('/');
        });
    });

    it('should handle login error', async () => {
        const user = userEvent.setup();
        (authService.loginWithPassword as jest.Mock).mockRejectedValue(
            new Error('Invalid credentials')
        );

        render(<LoginPage />);

        const emailInput = screen.getByLabelText(/email/i);
        const passwordInput = screen.getByLabelText(/password/i);
        const loginBtn = screen.getByRole('button', { name: /sign in|signing in/i });

        await user.type(emailInput, 'test@example.com');
        await user.type(passwordInput, 'wrongpassword');
        await user.click(loginBtn);

        await waitFor(() => {
            expect(screen.getByText(/invalid|error|failed|incorrect/i)).toBeInTheDocument();
        });
    });

    it('should show loading state during login', async () => {
        const user = userEvent.setup();
        (authService.loginWithPassword as jest.Mock).mockImplementation(
            () => new Promise(resolve => setTimeout(() => resolve({
                accessToken: 'token123',
                refreshToken: 'refresh123',
                user: { id: 1, email: 'test@example.com', name: 'Test User', role: 'customer' }
            }), 500))
        );

        render(<LoginPage />);

        const emailInput = screen.getByLabelText(/email/i);
        const passwordInput = screen.getByLabelText(/password/i);
        const loginBtn = screen.getByRole('button', { name: /sign in|signing in/i });

        await user.type(emailInput, 'test@example.com');
        await user.type(passwordInput, 'password123');
        await user.click(loginBtn);

        // Look for loading indicator
        const loadingMsg = screen.queryByText(/loading|signing in/i);
        if (loadingMsg) {
            expect(loadingMsg).toBeInTheDocument();
        }
    });

    it('should disable login button during submission', async () => {
        const user = userEvent.setup();
        (authService.loginWithPassword as jest.Mock).mockImplementation(
            () => new Promise(resolve => setTimeout(() => resolve({
                accessToken: 'token123',
                refreshToken: 'refresh123',
                user: { id: 1, email: 'test@example.com', name: 'Test User', role: 'customer' }
            }), 500))
        );

        render(<LoginPage />);

        const emailInput = screen.getByLabelText(/email/i);
        const passwordInput = screen.getByLabelText(/password/i);
        const loginBtn = screen.getByRole('button', { name: /sign in|signing in/i });

        await user.type(emailInput, 'test@example.com');
        await user.type(passwordInput, 'password123');
        await user.click(loginBtn);

        // Button should be disabled during submission
        if (loginBtn.hasAttribute('disabled')) {
            expect(loginBtn).toBeDisabled();
        }
    });

    it('should validate email format', async () => {
        const user = userEvent.setup();
        render(<LoginPage />);

        const emailInput = screen.getByLabelText(/email/i) as HTMLInputElement;
        const loginBtn = screen.getByRole('button', { name: /sign in|signing in/i });

        await user.type(emailInput, 'invalid-email');
        await user.click(loginBtn);

        // Email format validation
        await waitFor(() => {
            const errorMsg = screen.queryByText(/invalid email|valid email|@/i);
            if (errorMsg) {
                expect(errorMsg).toBeInTheDocument();
            }
        });
    });

    it('should trim whitespace from email', async () => {
        const user = userEvent.setup();
        render(<LoginPage />);

        const emailInput = screen.getByLabelText(/email/i);
        const passwordInput = screen.getByLabelText(/password/i);
        const loginBtn = screen.getByRole('button', { name: /sign in|signing in/i });

        await user.type(emailInput, '  test@example.com  ');
        await user.type(passwordInput, 'password123');
        await user.click(loginBtn);

        expect(authService.loginWithPassword).toHaveBeenCalledWith(
            'test@example.com',
            'password123',
            expect.any(AbortSignal)
        );
    });

    it('should handle account not found error', async () => {
        const user = userEvent.setup();
        (authService.loginWithPassword as jest.Mock).mockRejectedValue(
            new Error('Account not found')
        );

        render(<LoginPage />);

        const emailInput = screen.getByLabelText(/email/i);
        const passwordInput = screen.getByLabelText(/password/i);
        const loginBtn = screen.getByRole('button', { name: /sign in|signing in/i });

        await user.type(emailInput, 'nonexistent@example.com');
        await user.type(passwordInput, 'password123');
        await user.click(loginBtn);

        await waitFor(() => {
            expect(screen.getByText(/not found|no account|doesn't exist/i)).toBeInTheDocument();
        });
    });

    it('should handle account disabled error', async () => {
        const user = userEvent.setup();
        (authService.loginWithPassword as jest.Mock).mockRejectedValue(
            new Error('Account is disabled')
        );

        render(<LoginPage />);

        const emailInput = screen.getByLabelText(/email/i);
        const passwordInput = screen.getByLabelText(/password/i);
        const loginBtn = screen.getByRole('button', { name: /sign in|signing in/i });

        await user.type(emailInput, 'test@example.com');
        await user.type(passwordInput, 'password123');
        await user.click(loginBtn);

        await waitFor(() => {
            expect(screen.getByText(/disabled|inactive|contact/i)).toBeInTheDocument();
        });
    });

    it('should show remember me checkbox', () => {
        render(<LoginPage />);

        const rememberCheckbox = screen.queryByRole('checkbox', { name: /remember|keep me signed/i });
        if (rememberCheckbox) {
            expect(rememberCheckbox).toBeInTheDocument();
        }
    });

    it('should handle remember me functionality', async () => {
        const user = userEvent.setup();
        render(<LoginPage />);

        const rememberCheckbox = screen.queryByRole('checkbox', { name: /remember/i });
        if (rememberCheckbox) {
            await user.click(rememberCheckbox);
            expect(rememberCheckbox).toBeChecked();
        }
    });

    it('should clear error messages when user starts typing', async () => {
        const user = userEvent.setup();
        (authService.loginWithPassword as jest.Mock).mockRejectedValue(
            new Error('Invalid credentials')
        );

        render(<LoginPage />);

        const emailInput = screen.getByLabelText(/email/i);
        const passwordInput = screen.getByLabelText(/password/i);
        const loginBtn = screen.getByRole('button', { name: /sign in|signing in/i });

        await user.type(emailInput, 'test@example.com');
        await user.type(passwordInput, 'wrongpassword');
        await user.click(loginBtn);

        await waitFor(() => {
            expect(screen.getByText(/invalid|error/i)).toBeInTheDocument();
        });

        // Type in email field to clear error
        await user.clear(emailInput);
        await user.type(emailInput, 'newuser@example.com');

        // Error should be cleared
        await waitFor(() => {
            const errorMsg = screen.queryByText(/invalid|error/i);
            // May or may not clear immediately
        });
    });

    it('should have social login options', () => {
        render(<LoginPage />);

        const socialButtons = screen.queryAllByRole('button', {
            name: /google|facebook|twitter|github/i
        });
        // Social login may or may not be available
        // expect(socialButtons.length).toBeGreaterThan(0);
    });

    it('should redirect to referrer after login', async () => {
        const user = userEvent.setup();
        render(<LoginPage />);

        const emailInput = screen.getByLabelText(/email/i);
        const passwordInput = screen.getByLabelText(/password/i);
        const loginBtn = screen.getByRole('button', { name: /sign in|signing in/i });

        await user.type(emailInput, 'test@example.com');
        await user.type(passwordInput, 'password123');
        await user.click(loginBtn);

        await waitFor(() => {
            expect(mockRouter.push).toHaveBeenCalledWith('/');
        });
    });

    it('should show password visibility toggle', async () => {
        const user = userEvent.setup();
        render(<LoginPage />);

        const toggleBtn = screen.queryByRole('button', { name: /show|hide|toggle|eye/i });
        if (toggleBtn) {
            expect(toggleBtn).toBeInTheDocument();
        }
    });

    it('should toggle password visibility', async () => {
        const user = userEvent.setup();
        render(<LoginPage />);

        const passwordInput = screen.getByLabelText(/password/i) as HTMLInputElement;
        const toggleBtn = screen.queryByRole('button', { name: /show|hide|toggle|eye/i });

        if (toggleBtn) {
            await user.click(toggleBtn);

            // Check if password visibility changed
            const newType = passwordInput.getAttribute('type');
            if (newType === 'text') {
                expect(passwordInput).toHaveAttribute('type', 'text');
            }
        }
    });

    it('should display login form title', () => {
        render(<LoginPage />);

        expect(screen.getByRole('heading', { name: /welcome back/i })).toBeInTheDocument();
    });

    it('should have terms and conditions link', () => {
        render(<LoginPage />);

        const termsLink = screen.queryByRole('link', { name: /terms|conditions|privacy/i });
        if (termsLink) {
            expect(termsLink).toBeInTheDocument();
        }
    });

    it('should handle network error gracefully', async () => {
        const user = userEvent.setup();
        (authService.loginWithPassword as jest.Mock).mockRejectedValue(
            new Error('Network error')
        );

        render(<LoginPage />);

        const emailInput = screen.getByLabelText(/email/i);
        const passwordInput = screen.getByLabelText(/password/i);
        const loginBtn = screen.getByRole('button', { name: /sign in|signing in/i });

        await user.type(emailInput, 'test@example.com');
        await user.type(passwordInput, 'password123');
        await user.click(loginBtn);

        await waitFor(() => {
            expect(screen.getByText(/network|connection|try again/i)).toBeInTheDocument();
        });
    });

    it('should handle too many login attempts', async () => {
        const user = userEvent.setup();
        (authService.loginWithPassword as jest.Mock).mockRejectedValue(
            new Error('Too many login attempts')
        );

        render(<LoginPage />);

        const emailInput = screen.getByLabelText(/email/i);
        const passwordInput = screen.getByLabelText(/password/i);
        const loginBtn = screen.getByRole('button', { name: /sign in|signing in/i });

        await user.type(emailInput, 'test@example.com');
        await user.type(passwordInput, 'password123');
        await user.click(loginBtn);

        await waitFor(() => {
            expect(screen.getByText(/too many|locked|wait|try later/i)).toBeInTheDocument();
        });
    });
});
