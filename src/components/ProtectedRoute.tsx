import { Navigate, useLocation } from 'react-router-dom';
import type { ReactNode } from 'react';
import { getAccessToken } from '@/lib/api-client';

export default function ProtectedRoute({ children }: { children: ReactNode }) {
  const location = useLocation();
  if (!getAccessToken()) return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  return <>{children}</>;
}
