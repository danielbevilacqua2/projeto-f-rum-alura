import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { hospedesApi, reservasApi } from '../services/api';
import { ReservasPage } from './ReservasPage';

vi.mock('../services/api', async () => {
  const actual = await vi.importActual<typeof import('../services/api')>('../services/api');
  return {
    ...actual,
    hospedesApi: { listar: vi.fn() },
    reservasApi: { criar: vi.fn(), atualizar: vi.fn() },
  };
});

describe('ReservasPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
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
        totalReservas: 0,
        dataCriacao: '2026-05-01T10:00:00',
      },
    ]);
  });

  it('exibe hospede por ID + nome completo, calcula previa de 3 diarias = R$ 750,00 e cria reserva', async () => {
    vi.mocked(reservasApi.criar).mockResolvedValueOnce({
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
    });

    const user = userEvent.setup();
    render(
      <MemoryRouter>
        <ReservasPage />
      </MemoryRouter>
    );

    const selectHospede = await screen.findByLabelText(/Hóspede/i);
    await waitFor(() => expect(screen.getByText(/#10 — Carla Mendes/)).toBeInTheDocument());

    await user.selectOptions(selectHospede, '10');
    await user.type(screen.getByLabelText(/Data de Entrada/i), '2026-05-10');
    await user.type(screen.getByLabelText(/Data de Saída/i), '2026-05-13');
    await user.selectOptions(screen.getByLabelText(/Forma de Pagamento/i), 'PIX');

    expect(screen.getByTestId('reserva-preview')).toHaveTextContent('3 diária(s)');
    expect(screen.getByTestId('reserva-preview')).toHaveTextContent('750,00');

    await user.click(screen.getByRole('button', { name: /Confirmar Reserva/i }));

    expect(await screen.findByRole('status')).toHaveTextContent('2026000001');
  });

  it('bloqueia envio quando dataSaida for igual ou anterior a dataEntrada (RI-004)', async () => {
    const user = userEvent.setup();
    render(
      <MemoryRouter>
        <ReservasPage />
      </MemoryRouter>
    );

    const selectHospede = await screen.findByLabelText(/Hóspede/i);
    await waitFor(() => expect(screen.getByText(/#10 — Carla Mendes/)).toBeInTheDocument());

    await user.selectOptions(selectHospede, '10');
    await user.type(screen.getByLabelText(/Data de Entrada/i), '2026-05-13');
    await user.type(screen.getByLabelText(/Data de Saída/i), '2026-05-10');
    await user.click(screen.getByRole('button', { name: /Confirmar Reserva/i }));

    expect(await screen.findByRole('alert')).toHaveTextContent('posterior à data de entrada');
    expect(reservasApi.criar).not.toHaveBeenCalled();
  });
});
