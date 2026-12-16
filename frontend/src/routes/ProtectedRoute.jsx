import { Navigate, useLocation } from "react-router-dom";
import { useAuth } from "@/auth/AuthContext";

// Ported from the restaurant PrivateRoutes.jsx.
// No `loading` state: tokens live in memory, so there is nothing async to wait for (see F2.7).
export default function ProtectedRoute({ children }) {
    const { isAuthenticated } = useAuth();
    const location = useLocation();

    if (!isAuthenticated) {
        return <Navigate to="/login" state={{ from: location }} replace />;
    }

    return children;
}
