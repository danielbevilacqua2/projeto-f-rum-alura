import React, { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ConfirmDialog } from '../components/ConfirmDialog';
import { ApiError, hospedesApi, reservasApi } from '../services/api';
import { HospedeResponse, ReservaResponse } from '../types';
import { FORMAS_PAGAMENTO_LABEL, formatarBRL, formatarDataBR } from '../utils/formatters';

type AbaBusca = 'reservas' | 'hospedes';

interface ExclusaoAlvo {
  tipo: AbaBusca;
  id: number;
  descricao: string;
}

export function BuscaPage() {
  const navigate = useNavigate();

  const [aba, setAba] = useState<AbaBusca>('reservas');
  const [termo, setTermo] = useState('');
  const [reservas, setReservas] = useState<ReservaResponse[]>([]);
  const [hospedes, setHospedes] = useState<HospedeResponse[]>([]);
  const [loading, setLoading] = useState(false);
  const [erro, setErro] = useState<string | null>(null);
  const [sucesso, setSucesso] = useState<string | null>(null);
  const [alvoExclusao, setAlvoExclusao] = useState<ExclusaoAlvo | null>(null);

  const executarBusca = useCallback(async (filtro: string) => {
    setLoading(true);
    setErro(null);
    try {
      const [resReservas, resHospedes] = await Promise.all([
        reservasApi.listar(filtro),
        hospedesApi.listar(filtro),
      ]);
      setReservas(resReservas);
      setHospedes(resHospedes);
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Erro ao executar busca.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    executarBusca('');
  }, [executarBusca]);

  function handleSearchSubmit(event: React.FormEvent) {
    event.preventDefault();
    setSucesso(null);
    executarBusca(termo);
  }

  function handleLimpar() {
    setTermo('');
    setSucesso(null);
    executarBusca('');
  }

  async function confirmarExclusao() {
    if (!alvoExclusao) return;
    setErro(null);
    setSucesso(null);
    try {
      if (alvoExclusao.tipo === 'reservas') {
        await reservasApi.excluir(alvoExclusao.id);
        setSucesso(`Reserva ${alvoExclusao.descricao} excluída com sucesso.`);
      } else {
        await hospedesApi.excluir(alvoExclusao.id);
        setSucesso(`Hóspede ${alvoExclusao.descricao} excluído com sucesso.`);
      }
      setAlvoExclusao(null);
      await executarBusca(termo);
    } catch (err) {
      setAlvoExclusao(null);
      setErro(err instanceof ApiError ? err.message : 'Erro ao excluir registro.');
    }
  }

  return (
    <div>
      <div className="page-header">
        <h1>Sistema de Busca Unificado</h1>
      </div>

      {erro && (
        <div className="alert alert-error" role="alert">
          {erro}
        </div>
      )}
      {sucesso && (
        <div className="alert alert-success" role="status">
          {sucesso}
        </div>
      )}

      <div className="card">
        <form className="search-bar" onSubmit={handleSearchSubmit}>
          <input
            aria-label="Termo de busca"
            placeholder="Buscar por sobrenome parcial ou número da reserva (vazio lista todos)..."
            value={termo}
            onChange={(e) => setTermo(e.target.value)}
          />
          <button type="submit" className="btn btn-primary" disabled={loading}>
            {loading ? 'Buscando...' : 'Buscar'}
          </button>
          <button type="button" className="btn btn-secondary" onClick={handleLimpar}>
            Limpar
          </button>
        </form>

        <div className="tabs" role="tablist">
          <button
            type="button"
            role="tab"
            aria-selected={aba === 'reservas'}
            className={`tab-btn ${aba === 'reservas' ? 'active' : ''}`}
            onClick={() => setAba('reservas')}
          >
            Reservas ({reservas.length})
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={aba === 'hospedes'}
            className={`tab-btn ${aba === 'hospedes' ? 'active' : ''}`}
            onClick={() => setAba('hospedes')}
          >
            Hóspedes ({hospedes.length})
          </button>
        </div>

        {aba === 'reservas' ? (
          <div className="table-wrapper">
            <table>
              <thead>
                <tr>
                  <th>Nº Reserva</th>
                  <th>Hóspede</th>
                  <th>Check-in</th>
                  <th>Check-out</th>
                  <th>Diárias</th>
                  <th>Valor Total</th>
                  <th>Pagamento</th>
                  <th>Ações</th>
                </tr>
              </thead>
              <tbody>
                {reservas.map((r) => (
                  <tr key={r.id}>
                    <td>
                      <strong>{r.numeroReserva}</strong>
                    </td>
                    <td>{r.hospedeNomeCompleto}</td>
                    <td>{formatarDataBR(r.dataEntrada)}</td>
                    <td>{formatarDataBR(r.dataSaida)}</td>
                    <td>{r.quantidadeDiarias}</td>
                    <td>{formatarBRL(r.valorTotal)}</td>
                    <td>{FORMAS_PAGAMENTO_LABEL[r.formaPagamento]}</td>
                    <td className="actions-cell">
                      <button
                        type="button"
                        className="btn btn-secondary btn-sm"
                        onClick={() => navigate('/reservas', { state: { reservaParaEditar: r } })}
                      >
                        Editar
                      </button>
                      <button
                        type="button"
                        className="btn btn-danger btn-sm"
                        onClick={() =>
                          setAlvoExclusao({
                            tipo: 'reservas',
                            id: r.id,
                            descricao: `nº ${r.numeroReserva}`,
                          })
                        }
                      >
                        Excluir
                      </button>
                    </td>
                  </tr>
                ))}
                {reservas.length === 0 && (
                  <tr>
                    <td colSpan={8} style={{ textAlign: 'center', color: 'var(--muted)' }}>
                      Nenhuma reserva encontrada.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="table-wrapper">
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Nome Completo</th>
                  <th>Nascimento</th>
                  <th>Nacionalidade</th>
                  <th>Telefone</th>
                  <th>Reservas</th>
                  <th>Ações</th>
                </tr>
              </thead>
              <tbody>
                {hospedes.map((h) => (
                  <tr key={h.id}>
                    <td>#{h.id}</td>
                    <td>{h.nomeCompleto}</td>
                    <td>{formatarDataBR(h.dataNascimento)}</td>
                    <td>{h.nacionalidade}</td>
                    <td>{h.telefone}</td>
                    <td>{h.totalReservas}</td>
                    <td className="actions-cell">
                      <button
                        type="button"
                        className="btn btn-secondary btn-sm"
                        onClick={() => navigate('/hospedes', { state: { hospedeParaEditar: h } })}
                      >
                        Editar
                      </button>
                      <button
                        type="button"
                        className="btn btn-danger btn-sm"
                        onClick={() =>
                          setAlvoExclusao({
                            tipo: 'hospedes',
                            id: h.id,
                            descricao: h.nomeCompleto,
                          })
                        }
                      >
                        Excluir
                      </button>
                    </td>
                  </tr>
                ))}
                {hospedes.length === 0 && (
                  <tr>
                    <td colSpan={7} style={{ textAlign: 'center', color: 'var(--muted)' }}>
                      Nenhum hóspede encontrado.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <ConfirmDialog
        open={Boolean(alvoExclusao)}
        title="Confirmar exclusão"
        message={
          alvoExclusao
            ? `Tem certeza que deseja excluir ${
                alvoExclusao.tipo === 'reservas' ? 'a reserva' : 'o hóspede'
              } ${alvoExclusao.descricao}?`
            : ''
        }
        onConfirm={confirmarExclusao}
        onCancel={() => setAlvoExclusao(null)}
      />
    </div>
  );
}
