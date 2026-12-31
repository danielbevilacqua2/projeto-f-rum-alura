import React, { useEffect, useState } from 'react';
import { useAuth } from '../context/AuthContext';
import { ApiError, usuariosApi } from '../services/api';
import { Role, UsuarioResponse } from '../types';

export function UsuariosPage() {
  const { usuario: usuarioLogado } = useAuth();
  const [usuarios, setUsuarios] = useState<UsuarioResponse[]>([]);
  const [nome, setNome] = useState('');
  const [email, setEmail] = useState('');
  const [senha, setSenha] = useState('');
  const [role, setRole] = useState<Role>('FUNCIONARIO');
  const [erro, setErro] = useState<string | null>(null);
  const [sucesso, setSucesso] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  async function carregarUsuarios() {
    try {
      const data = await usuariosApi.listar();
      setUsuarios(data);
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Erro ao carregar usuários.');
    }
  }

  useEffect(() => {
    carregarUsuarios();
  }, []);

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    setErro(null);
    setSucesso(null);
    setSaving(true);
    try {
      await usuariosApi.criar({ nome, email, senha, role });
      setNome('');
      setEmail('');
      setSenha('');
      setRole('FUNCIONARIO');
      setSucesso('Usuário cadastrado com sucesso.');
      await carregarUsuarios();
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Erro ao cadastrar usuário.');
    } finally {
      setSaving(false);
    }
  }

  async function handleToggleStatus(target: UsuarioResponse) {
    setErro(null);
    setSucesso(null);
    try {
      await usuariosApi.alterarStatus(target.id, !target.ativo);
      setSucesso(`Usuário ${target.nome} ${target.ativo ? 'desativado' : 'ativado'} com sucesso.`);
      await carregarUsuarios();
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Erro ao alterar status do usuário.');
    }
  }

  return (
    <div>
      <div className="page-header">
        <h1>Gestão de Usuários (Somente Gerente)</h1>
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
        <h2 style={{ marginTop: 0 }}>Cadastrar Novo Usuário</h2>
        <form onSubmit={handleSubmit}>
          <div className="grid-2">
            <div className="form-group">
              <label htmlFor="usuario-nome">Nome completo</label>
              <input
                id="usuario-nome"
                value={nome}
                onChange={(e) => setNome(e.target.value)}
                required
                minLength={2}
              />
            </div>

            <div className="form-group">
              <label htmlFor="usuario-email">E-mail</label>
              <input
                id="usuario-email"
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                required
              />
            </div>

            <div className="form-group">
              <label htmlFor="usuario-senha">Senha (mínimo 8 caracteres)</label>
              <input
                id="usuario-senha"
                type="password"
                value={senha}
                onChange={(e) => setSenha(e.target.value)}
                required
                minLength={8}
              />
            </div>

            <div className="form-group">
              <label htmlFor="usuario-role">Cargo / Perfil</label>
              <select id="usuario-role" value={role} onChange={(e) => setRole(e.target.value as Role)}>
                <option value="FUNCIONARIO">FUNCIONARIO</option>
                <option value="GERENTE">GERENTE</option>
              </select>
            </div>
          </div>

          <button type="submit" className="btn btn-primary" disabled={saving}>
            {saving ? 'Cadastrando...' : 'Cadastrar Usuário'}
          </button>
        </form>
      </div>

      <div className="card">
        <h2 style={{ marginTop: 0 }}>Usuários Cadastrados</h2>
        <div className="table-wrapper">
          <table>
            <thead>
              <tr>
                <th>ID</th>
                <th>Nome</th>
                <th>E-mail</th>
                <th>Cargo</th>
                <th>Status</th>
                <th>Ações</th>
              </tr>
            </thead>
            <tbody>
              {usuarios.map((u) => {
                const isSelf = usuarioLogado?.id === u.id;
                return (
                  <tr key={u.id}>
                    <td>#{u.id}</td>
                    <td>{u.nome}</td>
                    <td>{u.email}</td>
                    <td>
                      <span className={`role-badge role-${u.role.toLowerCase()}`}>{u.role}</span>
                    </td>
                    <td>
                      <span className={`status-pill ${u.ativo ? 'status-ativo' : 'status-inativo'}`}>
                        {u.ativo ? 'Ativo' : 'Inativo'}
                      </span>
                    </td>
                    <td>
                      <button
                        type="button"
                        className={`btn btn-sm ${u.ativo ? 'btn-danger' : 'btn-primary'}`}
                        disabled={isSelf && u.ativo}
                        title={isSelf ? 'Você não pode desativar sua própria conta' : undefined}
                        onClick={() => handleToggleStatus(u)}
                      >
                        {u.ativo ? 'Desativar' : 'Ativar'}
                      </button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
