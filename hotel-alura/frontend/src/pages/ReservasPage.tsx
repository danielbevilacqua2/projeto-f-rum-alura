import React, { useEffect, useMemo, useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { ApiError, hospedesApi, reservasApi } from '../services/api';
import { FormaPagamento, HospedeResponse, ReservaResponse } from '../types';
import { calcularPreviaDiarias, FORMAS_PAGAMENTO_LABEL, formatarBRL } from '../utils/formatters';

interface LocationState {
  reservaParaEditar?: ReservaResponse;
}

const FORMAS_PAGAMENTO: FormaPagamento[] = [
  'CARTAO_CREDITO',
  'CARTAO_DEBITO',
  'PIX',
  'DINHEIRO',
  'BOLETO',
];

export function ReservasPage() {
  const location = useLocation();
  const navigate = useNavigate();
  const state = (location.state as LocationState | null) ?? null;
  const inicial = state?.reservaParaEditar;

  const [editandoId, setEditandoId] = useState<number | null>(inicial?.id ?? null);
  const [numeroReservaAtual, setNumeroReservaAtual] = useState<string | null>(inicial?.numeroReserva ?? null);
  const [hospedeId, setHospedeId] = useState<string>(inicial ? String(inicial.hospedeId) : '');
  const [dataEntrada, setDataEntrada] = useState(inicial?.dataEntrada ?? '');
  const [dataSaida, setDataSaida] = useState(inicial?.dataSaida ?? '');
  const [valorDiaria, setValorDiaria] = useState(inicial ? String(inicial.valorDiaria) : '250.00');
  const [formaPagamento, setFormaPagamento] = useState<FormaPagamento>(inicial?.formaPagamento ?? 'CARTAO_CREDITO');

  const [hospedes, setHospedes] = useState<HospedeResponse[]>([]);
  const [erro, setErro] = useState<string | null>(null);
  const [sucesso, setSucesso] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    hospedesApi
      .listar()
      .then(setHospedes)
      .catch((err) => setErro(err instanceof ApiError ? err.message : 'Erro ao carregar hóspedes.'));
  }, []);

  const previa = useMemo(
    () => calcularPreviaDiarias(dataEntrada, dataSaida, Number(valorDiaria)),
    [dataEntrada, dataSaida, valorDiaria]
  );

  function limparFormulario() {
    setEditandoId(null);
    setNumeroReservaAtual(null);
    setHospedeId('');
    setDataEntrada('');
    setDataSaida('');
    setValorDiaria('250.00');
    setFormaPagamento('CARTAO_CREDITO');
    navigate('/reservas', { replace: true, state: null });
  }

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    setErro(null);
    setSucesso(null);

    const diariaNum = Number(valorDiaria);
    if (!hospedeId) {
      setErro('Selecione um hóspede válido.');
      return;
    }
    if (!Number.isFinite(diariaNum) || diariaNum <= 0) {
      setErro('O valor da diária deve ser maior que zero.');
      return;
    }
    if (!previa) {
      setErro('A data de saída deve ser posterior à data de entrada.');
      return;
    }

    setSaving(true);
    try {
      const payload = {
        hospedeId: Number(hospedeId),
        dataEntrada,
        dataSaida,
        valorDiaria: diariaNum,
        formaPagamento,
      };
      if (editandoId) {
        const atualizada = await reservasApi.atualizar(editandoId, payload);
        setSucesso(
          `Reserva nº ${atualizada.numeroReserva} atualizada! Novo total: ${formatarBRL(atualizada.valorTotal)}.`
        );
      } else {
        const criada = await reservasApi.criar(payload);
        setSucesso(
          `Reserva nº ${criada.numeroReserva} criada com sucesso! Valor total: ${formatarBRL(criada.valorTotal)}.`
        );
      }
      limparFormulario();
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Erro ao salvar reserva.');
    } finally {
      setSaving(false);
    }
  }

  return (
    <div>
      <div className="page-header">
        <h1>{editandoId ? `Editar Reserva nº ${numeroReservaAtual}` : 'Nova Reserva'}</h1>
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
        <form onSubmit={handleSubmit}>
          <div className="grid-2">
            <div className="form-group">
              <label htmlFor="reserva-hospede">Hóspede (ID + Nome Completo)</label>
              <select
                id="reserva-hospede"
                value={hospedeId}
                onChange={(e) => setHospedeId(e.target.value)}
                required
              >
                <option value="">Selecione um hóspede...</option>
                {hospedes.map((h) => (
                  <option key={h.id} value={h.id}>
                    #{h.id} — {h.nomeCompleto}
                  </option>
                ))}
              </select>
            </div>

            <div className="form-group">
              <label htmlFor="reserva-pagamento">Forma de Pagamento</label>
              <select
                id="reserva-pagamento"
                value={formaPagamento}
                onChange={(e) => setFormaPagamento(e.target.value as FormaPagamento)}
              >
                {FORMAS_PAGAMENTO.map((fp) => (
                  <option key={fp} value={fp}>
                    {FORMAS_PAGAMENTO_LABEL[fp]}
                  </option>
                ))}
              </select>
            </div>

            <div className="form-group">
              <label htmlFor="reserva-entrada">Data de Entrada (Check-in)</label>
              <input
                id="reserva-entrada"
                type="date"
                value={dataEntrada}
                onChange={(e) => setDataEntrada(e.target.value)}
                required
              />
            </div>

            <div className="form-group">
              <label htmlFor="reserva-saida">Data de Saída (Check-out)</label>
              <input
                id="reserva-saida"
                type="date"
                value={dataSaida}
                onChange={(e) => setDataSaida(e.target.value)}
                required
              />
            </div>

            <div className="form-group">
              <label htmlFor="reserva-diaria">Valor da Diária (R$)</label>
              <input
                id="reserva-diaria"
                type="number"
                step="0.01"
                min="0.01"
                value={valorDiaria}
                onChange={(e) => setValorDiaria(e.target.value)}
                required
              />
            </div>
          </div>

          <div className="preview-box" data-testid="reserva-preview">
            {previa ? (
              <>
                <span>
                  Prévia: <strong>{previa.dias} diária(s)</strong> × {formatarBRL(Number(valorDiaria))}
                </span>
                <strong>Total estimado: {formatarBRL(previa.total)}</strong>
              </>
            ) : (
              <span style={{ color: 'var(--muted)' }}>
                Informe datas válidas (saída posterior à entrada) e diária positiva para calcular o total.
              </span>
            )}
          </div>

          <div style={{ display: 'flex', gap: '0.6rem' }}>
            <button type="submit" className="btn btn-primary" disabled={saving}>
              {saving ? 'Salvando...' : editandoId ? 'Atualizar Reserva' : 'Confirmar Reserva'}
            </button>
            {editandoId && (
              <button type="button" className="btn btn-secondary" onClick={limparFormulario}>
                Cancelar Edição
              </button>
            )}
          </div>
        </form>
      </div>
    </div>
  );
}
