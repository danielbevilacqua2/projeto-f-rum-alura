import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError, hospedesApi, reservasApi } from '../services/api';
import { BuscaPage } from './BuscaPage';

vi.mock('../services/api', async () => {
  const actual = await vi.importActual<typeof import('../services/api')>('../services/api');
  return {
    ...actual,
    hospedesApi: { listar: vi.fn(), excluir: vi.fn() },
    reservasApi: { listar: vi.fn(), excluir: vi.fn() },
  };
});

describe('BuscaPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(reservasApi.listar).mockResolvedValue([
      {
        id: 1,
        numeroReserva: '2026000001',
        hospedeId: 10,
        hospedeNomeCompleto: 'Carla Mendes',
        hospedeSobrenome: 'Mendes',
        dataEntrada: '2026-05-10',
        dataSaida: '2026-05-13',
        quantidadeDiarias: 3,
        valorDiaria: 250,
        valorTotal: 750,
        formaPagamento: 'PIX',
        usuarioId: 1,
        usuarioNome: 'Gerente',
        dataCriacao: '2026-05-01T10:00:00',
      },
    ]);
    vi.mocked(hospedesApi.listar).mockResolvedValue([
      {
        id: 10,
        nome: 'Carla',
        sobrenome: 'Mendes',
        nomeCompleto: 'Carla Mendes',
        dataNascimento: '1991-08-15',
        nacionalidade: 'Brasileira',
        telefone: '(11) 98765-4321',
        usuarioId: 1,
        usuarioNome: 'Gerente',
        totalReservas: 1,
        dataCriacao: '2026-05-01T10:00:00',
      },
      {
        id: 11,
        nome: 'Rafael',
        sobrenome: 'Bevilacqua',
        nomeCompleto: 'Rafael Bevilacqua',
        dataNascimento: '1990-01-01',
        nacionalidade: 'Brasileira',
        telefone: '(11) 91111-2222',
        usuarioId: 1,
        usuarioNome: 'Gerente',
        totalReservas: 0,
        dataCriacao: '2026-05-01T10:00:00',
      },
    ]);
  });

  it('lista reservas e hospedes (inclusive sem reserva) e permite alternar abas (RF-004)', async () => {
    const user = userEvent.setup();
    render(
      <MemoryRouter>
        <BuscaPage />
      </MemoryRouter>
    );

    expect(await screen.findByText('2026000001')).toBeInTheDocument();

    await user.click(screen.getByRole('tab', { name: /Hóspedes \(2\)/i }));
    expect(await screen.findByText('Rafael Bevilacqua')).toBeInTheDocument();
  });

  it('exibe alerta claro quando exclusao de hospede retorna 409 Conflict (RF-002)', async () => {
    vi.mocked(hospedesApi.excluir).mockRejectedValueOnce(
      new ApiError('Não é possível excluir o hóspede pois existem reservas vinculadas.', 409)
    );

    const user = userEvent.setup();
    render(
      <MemoryRouter>
        <BuscaPage />
      </MemoryRouter>
    );

    await user.click(await screen.findByRole('tab', { name: /Hóspedes \(2\)/i }));
    const excluirButtons = await screen.findAllByRole('button', { name: /^Excluir$/i });
    await user.click(excluirButtons[0]);

    await user.click(screen.getByRole('button', { name: /Confirmar exclusão/i }));

    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent('existem reservas vinculadas');
    });
  });
});
