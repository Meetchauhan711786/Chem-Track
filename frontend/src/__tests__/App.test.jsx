import React from 'react';
import { render, screen, fireEvent } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { describe, it, expect, vi } from 'vitest';
import LoginPage from '../components/LoginPage';
import Sidebar from '../components/Sidebar';
import ChangePasswordModal from '../components/ChangePasswordModal';

function renderWithProviders(ui) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={client}>
      <MemoryRouter>{ui}</MemoryRouter>
    </QueryClientProvider>
  );
}

describe('Chem-Track Auth & RBAC UI', () => {
  it('renders Sign In with password visibility toggle and Forgot Password switch', () => {
    renderWithProviders(<LoginPage onLoginSuccess={vi.fn()} />);

    const passInput = screen.getByLabelText('Password');
    expect(passInput).toHaveAttribute('type', 'password');

    const eyeBtn = screen.getByLabelText('Show password');
    fireEvent.click(eyeBtn);
    expect(passInput).toHaveAttribute('type', 'text');

    fireEvent.click(screen.getByText('Forgot / Reset Password?'));
    expect(screen.getByText('Verify Identity & Reset Password')).toBeInTheDocument();
  });

  it('Sign Up form excludes Role and Department dropdowns (Admin-assigned only)', () => {
    renderWithProviders(<LoginPage onLoginSuccess={vi.fn()} />);
    fireEvent.click(screen.getByText('Sign Up (New User)'));

    expect(screen.getByText('Create Employee Account')).toBeInTheDocument();
    expect(screen.queryByLabelText(/Role/i)).not.toBeInTheDocument();
    expect(screen.queryByLabelText(/Department/i)).not.toBeInTheDocument();
  });

  it('displays forced Change Password screen cleanly when mustChangePassword is true', () => {
    renderWithProviders(
      <ChangePasswordModal
        forced
        currentUser={{ fullName: 'Rohan Patel', username: 'rohan' }}
        onSuccess={vi.fn()}
        onLogout={vi.fn()}
      />
    );
    expect(screen.getByText('Password Update Required')).toBeInTheDocument();
    expect(screen.getByText('Update Password')).toBeInTheDocument();
  });

  it('enforces role-based Sidebar navigation for USER vs ADMIN', () => {
    const { rerender } = renderWithProviders(
      <Sidebar currentUser={{ fullName: 'New Hire', role: 'USER', employeeCode: 'EMP-9' }} onLogout={vi.fn()} />
    );
    expect(screen.getByText('Inventory System')).toBeInTheDocument();
    expect(screen.queryByText('User & Role Management')).not.toBeInTheDocument();
    expect(screen.queryByText('ALCOA+ Audit Trail')).not.toBeInTheDocument();

    rerender(
      <QueryClientProvider client={new QueryClient()}>
        <MemoryRouter>
          <Sidebar currentUser={{ fullName: 'Plant Admin', role: 'ADMIN', employeeCode: 'EMP-1' }} onLogout={vi.fn()} />
        </MemoryRouter>
      </QueryClientProvider>
    );
    expect(screen.getByText('User & Role Management')).toBeInTheDocument();
    expect(screen.getByText('ALCOA+ Audit Trail')).toBeInTheDocument();
  });
});
