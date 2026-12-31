import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export function Layout() {
  const { usuario, isGerente, logout } = useAuth();
  const navigate = useNavigate();

  function handleLogout() {
    logout();
    navigate('/login', { replace: true });
  }

  return (
    <div className="app-shell">
      <header className="topbar">
        <div className="topbar-inner">
          <Link to="/" className="brand">
            <span className="brand-mark">HA</span>
            <span className="brand-title">Hotel Alura</span>
          </Link>

          <nav className="nav-links" aria-label="Navegação principal">
            <NavLink to="/" end className={({ isActive }) => (isActive ? 'nav-link active' : 'nav-link')}>
              Dashboard
            </NavLink>
            <NavLink to="/hospedes" className={({ isActive }) => (isActive ? 'nav-link active' : 'nav-link')}>
              Hóspedes
            </NavLink>
            <NavLink to="/reservas" className={({ isActive }) => (isActive ? 'nav-link active' : 'nav-link')}>
              Reservas
            </NavLink>
            <NavLink to="/busca" className={({ isActive }) => (isActive ? 'nav-link active' : 'nav-link')}>
              Busca
            </NavLink>
            {isGerente && (
              <NavLink to="/usuarios" className={({ isActive }) => (isActive ? 'nav-link active' : 'nav-link')}>
                Usuários
              </NavLink>
            )}
          </nav>

          <div className="user-bar">
            {usuario && (
              <div className="user-info" data-testid="header-user-info">
                <span className="user-name">{usuario.nome}</span>
                <span className={`role-badge role-${usuario.role.toLowerCase()}`}>{usuario.role}</span>
              </div>
            )}
            <button type="button" className="btn btn-outline-light" onClick={handleLogout}>
              Sair
            </button>
          </div>
        </div>
      </header>

      <main className="main-content">
        <Outlet />
      </main>
    </div>
  );
}
