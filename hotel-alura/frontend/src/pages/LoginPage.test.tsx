import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthProvider } from '../context/AuthContext';
import { ApiError, authApi } from '../services/api';
import { LoginPage } from './LoginPage';

vi.mock('../services/api', async () => {
  const actual = await vi.importActual<typeof import('../services/api')>('../services/api');
  return {
    ...actual,
    authApi: {
      login: vi.fn(),
      me: vi.fn(),
    },
  };
});

describe('LoginPage', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.clearAllMocks();
  });

  it('realiza login com sucesso e armazena usuario autenticado', async () => {
    vi.mocked(authApi.login).mockResolvedValueOnce({
      token: 'fake-jwt',
      tipo: 'Bearer',
      expiraEm: '2026-12-31T23:59:59Z',
      usuario: { id: 1, nome: 'Gerente Hotel Alura', email: 'gerente@hotelalura.com', role: 'GERENTE' },
    });

    const user = userEvent.setup();
    render(
      <MemoryRouter initialEntries={['/login']}>
        <AuthProvider>
          <LoginPage />
        </AuthProvider>
      </MemoryRouter>
    );

    await user.type(screen.getByLabelText(/E-mail/i), 'gerente@hotelalura.com');
    await user.type(screen.getByLabelText(/Senha/i), 'Gerente@2026');
    await user.click(screen.getByRole('button', { name: /Entrar/i }));

    await waitFor(() => {
      expect(authApi.login).toHaveBeenCalledWith('gerente@hotelalura.com', 'Gerente@2026');
      expect(localStorage.getItem('hotel_alura_token')).toBe('fake-jwt');
    });
  });

  it('exibe mensagem de erro ProblemDetail quando credenciais forem invalidas (401)', async () => {
    vi.mocked(authApi.login).mockRejectedValueOnce(
      new ApiError('Credenciais inválidas ou usuário inativo.', 401)
    );

    const user = userEvent.setup();
    render(
      <MemoryRouter initialEntries={['/login']}>
        <AuthProvider>
          <LoginPage />
        </AuthProvider>
      </MemoryRouter>
    );

    await user.type(screen.getByLabelText(/E-mail/i), 'gerente@hotelalura.com');
    await user.type(screen.getByLabelText(/Senha/i), 'SenhaErrada');
    await user.click(screen.getByRole('button', { name: /Entrar/i }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Credenciais inválidas ou usuário inativo.');
  });
});
