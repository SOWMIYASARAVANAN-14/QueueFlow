import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { LoadingSpinner } from './Common';

export function ProtectedRoute({ allowedRoles, children }) {
  const { isAuthenticated, user, loading, homePathForRole } = useAuth();
  const location = useLocation();

  if (loading) {
    return <LoadingSpinner text="Checking session…" />;
  }
  if (!isAuthenticated) {
    return <Navigate to="/login" state={{ from: location }} replace />;
  }
  if (allowedRoles && !allowedRoles.includes(user?.role)) {
    return <Navigate to={homePathForRole(user?.role)} replace />;
  }
  return children;
}
