import { Link, Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function ProtectedRoute({ allowedRoles, children }) {
  const { user, loading } = useAuth();
  const location = useLocation();

  if (loading) {
    return (
      <div role="status" className="min-h-screen flex items-center justify-center bg-[#F5F7F6] dark:bg-[#0B1411]">
        <div className="flex flex-col items-center gap-3">
          <div className="h-9 w-9 rounded-full border-3 border-emerald-200 border-t-emerald-800 animate-spin" />
          <p className="text-sm text-slate-600 dark:text-slate-300 font-medium">Loading MediCare workspace...</p>
        </div>
      </div>
    );
  }

  if (!user) {
    return <Navigate to="/login" state={{ from: location }} replace />;
  }

  if (allowedRoles && !allowedRoles.includes(user.role)) {
    return (
      <div role="alert" className="card-surface p-8 text-center max-w-md mx-auto mt-12 space-y-4">
        <h2 className="text-lg font-semibold text-slate-900 dark:text-white">Access Restricted</h2>
        <p className="text-sm text-slate-500 dark:text-slate-400">
          Your role ({user.role}) does not have permission to access this module.
        </p>
        <div>
          <Link to="/dashboard" className="btn-primary inline-flex">
            Return to Dashboard
          </Link>
        </div>
      </div>
    );
  }

  return children;
}
