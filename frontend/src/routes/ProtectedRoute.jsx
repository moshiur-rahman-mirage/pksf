import { Navigate, useLocation } from "react-router-dom";
import { useAuth } from "@/auth/AuthContext";

export default function ProtectedRoute({ children }) {
    const { isAuthenticated, loading } = useAuth();
    const location = useLocation();

    // After a reload we are asking the server to restore the session.
    // Redirecting now would wrongly send a logged-in user to /login.
    if (loading) {
        return <p className="p-8 text-center text-gray-600">Restoring session...</p>;
    }

    if (!isAuthenticated) {
        return <Navigate to="/login" state={{ from: location }} replace />;
    }

    return children;
}
