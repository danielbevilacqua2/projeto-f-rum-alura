import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { Layout } from './components/Layout';
import { ProtectedRoute } from './components/ProtectedRoute';
import { RoleGuard } from './components/RoleGuard';
import { AuthProvider } from './context/AuthContext';
import { BuscaPage } from './pages/BuscaPage';
import { DashboardPage } from './pages/DashboardPage';
import { HospedesPage } from './pages/HospedesPage';
import { LoginPage } from './pages/LoginPage';
import { ReservasPage } from './pages/ReservasPage';
import { UsuariosPage } from './pages/UsuariosPage';

export function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route element={<ProtectedRoute />}>
            <Route element={<Layout />}>
              <Route path="/" element={<DashboardPage />} />
              <Route path="/hospedes" element={<HospedesPage />} />
              <Route path="/reservas" element={<ReservasPage />} />
              <Route path="/busca" element={<BuscaPage />} />
              <Route
                path="/usuarios"
                element={
                  <RoleGuard allowedRole="GERENTE">
                    <UsuariosPage />
                  </RoleGuard>
                }
              />
            </Route>
          </Route>
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}

export default App;
