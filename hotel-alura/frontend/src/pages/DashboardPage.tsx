import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { hospedesApi, reservasApi } from '../services/api';
import { formatarBRL } from '../utils/formatters';

export function DashboardPage() {
  const { usuario, isGerente } = useAuth();
  const [totalHospedes, setTotalHospedes] = useState(0);
  const [totalReservas, setTotalReservas] = useState(0);
  const [receitaTotal, setReceitaTotal] = useState(0);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([hospedesApi.listar(), reservasApi.listar()])
      .then(([hospedes, reservas]) => {
        setTotalHospedes(hospedes.length);
        setTotalReservas(reservas.length);
        setReceitaTotal(reservas.reduce((acc, r) => acc + r.valorTotal, 0));
      })
      .finally(() => setLoading(false));
  }, []);

  return (
    <div>
      <div className="page-header">
        <div>
          <h1>Bem-vindo, {usuario?.nome}</h1>
          <p style={{ margin: '0.25rem 0 0', color: 'var(--muted)' }}>
            Perfil ativo: <strong>{usuario?.role}</strong>
          </p>
        </div>
      </div>

      <div className="grid-3" style={{ marginBottom: '1.5rem' }}>
        <div className="stat-card">
          <div className="stat-label">Hóspedes Cadastrados</div>
          <div className="stat-value">{loading ? '...' : totalHospedes}</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Reservas Registradas</div>
          <div className="stat-value">{loading ? '...' : totalReservas}</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Volume em Reservas</div>
          <div className="stat-value">{loading ? '...' : formatarBRL(receitaTotal)}</div>
        </div>
      </div>

      <div className="card">
        <h2 style={{ marginTop: 0 }}>Ações Rápidas</h2>
        <div style={{ display: 'flex', gap: '0.75rem', flexWrap: 'wrap' }}>
          <Link to="/hospedes" className="btn btn-primary">
            Cadastrar Hóspede
          </Link>
          <Link to="/reservas" className="btn btn-primary">
            Nova Reserva
          </Link>
          <Link to="/busca" className="btn btn-secondary">
            Buscar Reservas e Hóspedes
          </Link>
          {isGerente && (
            <Link to="/usuarios" className="btn btn-secondary">
              Gerenciar Usuários
            </Link>
          )}
        </div>
      </div>
    </div>
  );
}
