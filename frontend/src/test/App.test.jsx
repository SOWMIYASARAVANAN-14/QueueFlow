import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { StatusBadge, RoleBadge, StatCard, ConfirmDialog } from '../components/Common';
import { LoginPage } from '../pages/public/LoginPage';
import { RegisterPage } from '../pages/public/RegisterPage';
import { ToastProvider } from '../context/ToastContext';
import { AuthProvider } from '../context/AuthContext';
import { authApi } from '../api/services';
import { extractErrorMessage } from '../api/client';

vi.mock('../api/services', () => ({
  authApi: {
    login: vi.fn(),
    register: vi.fn(),
    me: vi.fn().mockRejectedValue(new Error('No session')),
    logout: vi.fn(),
  },
  queueApi: {
    board: vi.fn().mockResolvedValue({ waitingCount: 2, completedCount: 5, averageWaitMinutes: 10, waiting: [] }),
  },
  notificationApi: {
    unreadCount: vi.fn().mockResolvedValue({ unreadCount: 0 }),
  },
}));

function wrap(ui) {
  return render(
    <MemoryRouter>
      <ToastProvider>
        <AuthProvider>{ui}</AuthProvider>
      </ToastProvider>
    </MemoryRouter>
  );
}

describe('QueueFlow UI Components', () => {
  it('renders StatusBadge and RoleBadge accurately', () => {
    render(
      <>
        <StatusBadge status="SERVING" />
        <RoleBadge role="ADMIN" />
      </>
    );
    expect(screen.getByText('SERVING')).toBeInTheDocument();
    expect(screen.getByText('ADMIN')).toBeInTheDocument();
  });

  it('renders StatCard with label and numeric value', () => {
    render(<StatCard icon={<span>●</span>} label="Waiting Customers" value={14} sub="Today" />);
    expect(screen.getByText('Waiting Customers')).toBeInTheDocument();
    expect(screen.getByText('14')).toBeInTheDocument();
  });

  it('handles ConfirmDialog confirm and cancel callbacks', () => {
    const onConfirm = vi.fn();
    const onCancel = vi.fn();
    render(
      <ConfirmDialog open title="Cancel booking?" message="This cannot be undone." onConfirm={onConfirm} onCancel={onCancel} />
    );
    fireEvent.click(screen.getByText('Confirm'));
    expect(onConfirm).toHaveBeenCalledTimes(1);
    fireEvent.click(screen.getByText('Cancel'));
    expect(onCancel).toHaveBeenCalledTimes(1);
  });
});

describe('Authentication Forms & Validation', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.clearAllMocks();
  });

  it('validates empty login submission', async () => {
    wrap(<LoginPage />);
    fireEvent.click(screen.getByRole('button', { name: /sign in/i }));
    expect(await screen.findByRole('alert')).toHaveTextContent(/enter your email and password/i);
    expect(authApi.login).not.toHaveBeenCalled();
  });

  it('validates registration password length and mismatch', async () => {
    wrap(<RegisterPage />);
    fireEvent.change(screen.getByLabelText(/full name/i), { target: { value: 'Sowmiya' } });
    fireEvent.change(screen.getByLabelText(/email address/i), { target: { value: 'sowmiya@example.com' } });
    fireEvent.change(screen.getByLabelText(/^password$/i), { target: { value: 'short' } });
    fireEvent.change(screen.getByLabelText(/confirm password/i), { target: { value: 'short' } });
    fireEvent.click(screen.getByRole('button', { name: /create account/i }));
    expect(await screen.findByRole('alert')).toHaveTextContent(/at least 8 characters/i);

    fireEvent.change(screen.getByLabelText(/^password$/i), { target: { value: 'StrongPass123' } });
    fireEvent.change(screen.getByLabelText(/confirm password/i), { target: { value: 'Different123' } });
    fireEvent.click(screen.getByRole('button', { name: /create account/i }));
    expect(await screen.findByRole('alert')).toHaveTextContent(/do not match/i);
  });

  it('calls login API with valid credentials', async () => {
    authApi.login.mockResolvedValueOnce({
      token: 'jwt-123',
      tokenType: 'Bearer',
      userId: 1,
      fullName: 'Priya Kumar',
      email: 'priya@example.com',
      role: 'CUSTOMER',
    });
    wrap(<LoginPage />);
    fireEvent.change(screen.getByLabelText(/email address/i), { target: { value: 'priya@example.com' } });
    fireEvent.change(screen.getByLabelText(/password/i), { target: { value: 'StrongPass123' } });
    fireEvent.click(screen.getByRole('button', { name: /sign in/i }));
    await waitFor(() => expect(authApi.login).toHaveBeenCalledWith({ email: 'priya@example.com', password: 'StrongPass123' }));
  });

  it('extracts structured backend error messages', () => {
    expect(extractErrorMessage({ response: { data: { message: 'Slot is full.' } } })).toBe('Slot is full.');
    expect(extractErrorMessage({ message: 'Network Error' })).toBe('Network Error');
  });
});
