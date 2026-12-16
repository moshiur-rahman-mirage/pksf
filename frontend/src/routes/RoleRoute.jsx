import { Navigate, Outlet, useLocation } from "react-router-dom";
import { useAuth } from "@/auth/AuthContext";


export default function RoleRoute({ allow, children }) {
    const { user, isAuthenticated, loading } = useAuth();
    const location = useLocation();

    if (loading) {
        return <p className="p-8 text-center text-gray-600">Restoring session...</p>;
    }

    if (!isAuthenticated) {
        return <Navigate to="/login" state={{ from: location }} replace />;
    }

    if (!allow.includes(user.role)) {
        return <Navigate to="/403" replace />;
    }

    return children ?? <Outlet />;
}
