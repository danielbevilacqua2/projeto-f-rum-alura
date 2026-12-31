import React from 'react';
import { Navigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { Role } from '../types';

interface RoleGuardProps {
  allowedRole: Role;
  children: React.ReactNode;
}

export function RoleGuard({ allowedRole, children }: RoleGuardProps) {
  const { usuario } = useAuth();

  if (!usuario || usuario.role !== allowedRole) {
    return <Navigate to="/" replace />;
  }

  return <>{children}</>;
}
