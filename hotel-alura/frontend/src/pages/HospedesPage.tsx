import React, { useEffect, useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { ApiError, hospedesApi } from '../services/api';
import { HospedeResponse } from '../types';
import { aplicarMascaraTelefone, formatarDataBR } from '../utils/formatters';

interface LocationState {
  hospedeParaEditar?: HospedeResponse;
}

export function HospedesPage() {
  const location = useLocation();
  const navigate = useNavigate();
  const state = (location.state as LocationState | null) ?? null;

  const [editandoId, setEditandoId] = useState<number | null>(state?.hospedeParaEditar?.id ?? null);
  const [nome, setNome] = useState(state?.hospedeParaEditar?.nome ?? '');
  const [sobrenome, setSobrenome] = useState(state?.hospedeParaEditar?.sobrenome ?? '');
  const [dataNascimento, setDataNascimento] = useState(state?.hospedeParaEditar?.dataNascimento ?? '');
  const [nacionalidade, setNacionalidade] = useState(state?.hospedeParaEditar?.nacionalidade ?? 'Brasileira');
  const [telefone, setTelefone] = useState(state?.hospedeParaEditar?.telefone ?? '');

  const [hospedes, setHospedes] = useState<HospedeResponse[]>([]);
  const [erro, setErro] = useState<string | null>(null);
  const [sucesso, setSucesso] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  async function carregar() {
    try {
      const lista = await hospedesApi.listar();
      setHospedes(lista);
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Erro ao listar hóspedes.');
    }
  }

  useEffect(() => {
    carregar();
  }, []);

  function limparFormulario() {
    setEditandoId(null);
    setNome('');
    setSobrenome('');
    setDataNascimento('');
    setNacionalidade('Brasileira');
    setTelefone('');
    navigate('/hospedes', { replace: true, state: null });
  }

  function preencherEdicao(h: HospedeResponse) {
    setEditandoId(h.id);
    setNome(h.nome);
    setSobrenome(h.sobrenome);
    setDataNascimento(h.dataNascimento);
    setNacionalidade(h.nacionalidade);
    setTelefone(h.telefone);
    setErro(null);
    setSucesso(null);
  }

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    setErro(null);
    setSucesso(null);
    setSaving(true);
    try {
      const payload = { nome, sobrenome, dataNascimento, nacionalidade, telefone };
      if (editandoId) {
        await hospedesApi.atualizar(editandoId, payload);
        setSucesso('Hóspede atualizado com sucesso.');
      } else {
        await hospedesApi.criar(payload);
        setSucesso('Hóspede cadastrado com sucesso.');
      }
      limparFormulario();
      await carregar();
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Erro ao salvar hóspede.');
    } finally {
      setSaving(false);
    }
  }

  return (
    <div>
      <div className="page-header">
        <h1>{editandoId ? `Editar Hóspede #${editandoId}` : 'Cadastro de Hóspedes'}</h1>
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
              <label htmlFor="hospede-nome">Nome</label>
              <input id="hospede-nome" value={nome} onChange={(e) => setNome(e.target.value)} required />
            </div>

            <div className="form-group">
              <label htmlFor="hospede-sobrenome">Sobrenome</label>
              <input
                id="hospede-sobrenome"
                value={sobrenome}
                onChange={(e) => setSobrenome(e.target.value)}
                required
              />
            </div>

            <div className="form-group">
              <label htmlFor="hospede-nascimento">Data de Nascimento</label>
              <input
                id="hospede-nascimento"
                type="date"
                value={dataNascimento}
                onChange={(e) => setDataNascimento(e.target.value)}
                required
              />
            </div>

            <div className="form-group">
              <label htmlFor="hospede-nacionalidade">Nacionalidade</label>
              <input
                id="hospede-nacionalidade"
                value={nacionalidade}
                onChange={(e) => setNacionalidade(e.target.value)}
                required
              />
            </div>

            <div className="form-group">
              <label htmlFor="hospede-telefone">Telefone</label>
              <input
                id="hospede-telefone"
                value={telefone}
                onChange={(e) => setTelefone(aplicarMascaraTelefone(e.target.value))}
                placeholder="(11) 99999-9999"
                required
              />
            </div>
          </div>

          <div style={{ display: 'flex', gap: '0.6rem' }}>
            <button type="submit" className="btn btn-primary" disabled={saving}>
              {saving ? 'Salvando...' : editandoId ? 'Atualizar Hóspede' : 'Salvar Hóspede'}
            </button>
            {editandoId && (
              <button type="button" className="btn btn-secondary" onClick={limparFormulario}>
                Cancelar Edição
              </button>
            )}
          </div>
        </form>
      </div>

      <div className="card">
        <h2 style={{ marginTop: 0 }}>Hóspedes Recentes</h2>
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
                  <td>
                    <button type="button" className="btn btn-secondary btn-sm" onClick={() => preencherEdicao(h)}>
                      Editar
                    </button>
                  </td>
                </tr>
              ))}
              {hospedes.length === 0 && (
                <tr>
                  <td colSpan={7} style={{ textAlign: 'center', color: 'var(--muted)' }}>
                    Nenhum hóspede cadastrado ainda.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
