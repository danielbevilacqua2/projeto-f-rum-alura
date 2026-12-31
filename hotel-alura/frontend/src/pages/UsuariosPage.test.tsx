import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { Layout } from '../components/Layout';
import { RoleGuard } from '../components/RoleGuard';
import { AuthProvider } from '../context/AuthContext';
import { authApi, usuariosApi } from '../services/api';
import { UsuariosPage } from './UsuariosPage';

vi.mock('../services/api', async () => {
  const actual = await vi.importActual<typeof import('../services/api')>('../services/api');
  return {
    ...actual,
    authApi: { login: vi.fn(), me: vi.fn() },
    usuariosApi: { listar: vi.fn(), criar: vi.fn(), alterarStatus: vi.fn() },
  };
});

describe('Controle de acesso por perfil (RF-001 / RI-002)', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.clearAllMocks();
  });

  it('oculta menu Usuarios e redireciona FUNCIONARIO para / ao tentar acessar /usuarios', async () => {
    localStorage.setItem('hotel_alura_token', 'jwt-func');
    localStorage.setItem(
      'hotel_alura_user',
      JSON.stringify({ id: 2, nome: 'Lucas Recepção', email: 'lucas@hotelalura.com', role: 'FUNCIONARIO' })
    );
    vi.mocked(authApi.me).mockResolvedValue({
      id: 2,
      nome: 'Lucas Recepção',
      email: 'lucas@hotelalura.com',
      role: 'FUNCIONARIO',
    });

    render(
      <MemoryRouter initialEntries={['/usuarios']}>
        <AuthProvider>
          <Routes>
            <Route element={<Layout />}>
              <Route path="/" element={<div>Dashboard Principal</div>} />
              <Route
                path="/usuarios"
                element={
                  <RoleGuard allowedRole="GERENTE">
                    <UsuariosPage />
                  </RoleGuard>
                }
              />
            </Route>
          </Routes>
        </AuthProvider>
      </MemoryRouter>
    );

    expect(await screen.findByText('Dashboard Principal')).toBeInTheDocument();
    expect(screen.getByTestId('header-user-info')).toHaveTextContent('Lucas Recepção');
    expect(screen.getByTestId('header-user-info')).toHaveTextContent('FUNCIONARIO');
    expect(screen.queryByRole('link', { name: /Usuários/i })).not.toBeInTheDocument();
  });

  it('permite GERENTE acessar /usuarios e desabilita desativacao da propria conta', async () => {
    localStorage.setItem('hotel_alura_token', 'jwt-gerente');
    localStorage.setItem(
      'hotel_alura_user',
      JSON.stringify({ id: 1, nome: 'Gerente Hotel Alura', email: 'gerente@hotelalura.com', role: 'GERENTE' })
    );
    vi.mocked(authApi.me).mockResolvedValue({
      id: 1,
      nome: 'Gerente Hotel Alura',
      email: 'gerente@hotelalura.com',
      role: 'GERENTE',
    });
    vi.mocked(usuariosApi.listar).mockResolvedValue([
      {
        id: 1,
        nome: 'Gerente Hotel Alura',
        email: 'gerente@hotelalura.com',
        role: 'GERENTE',
        ativo: true,
        dataCriacao: '2026-05-01T10:00:00',
      },
    ]);

    render(
      <MemoryRouter initialEntries={['/usuarios']}>
        <AuthProvider>
          <Routes>
            <Route element={<Layout />}>
              <Route
                path="/usuarios"
                element={
                  <RoleGuard allowedRole="GERENTE">
                    <UsuariosPage />
                  </RoleGuard>
                }
              />
            </Route>
          </Routes>
        </AuthProvider>
      </MemoryRouter>
    );

    expect(await screen.findByText(/Gestão de Usuários/i)).toBeInTheDocument();
    const btnDesativar = await screen.findByRole('button', { name: /Desativar/i });
    expect(btnDesativar).toBeDisabled();
  });
});
