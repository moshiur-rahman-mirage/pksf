import { Link, NavLink, useNavigate } from "react-router-dom";
import { useAuth } from "@/auth/AuthContext";

// Ported from the restaurant Shared/Navbar/Navbar.jsx (Firebase user, theme switcher
// and daisyUI classes removed; shows email + role from our JWT instead).
export default function Navbar() {
    const { user, isAuthenticated, logout } = useAuth();
    const navigate = useNavigate();

    const handleLogout = async () => {
        try {
            await logout();
        } finally {
            navigate("/login");
        }
    };

    return (
        <header className="bg-slate-800 text-white">
            <div className="mx-auto flex max-w-7xl items-center justify-between p-3">
                <div className="flex items-center gap-6">
                    <Link to="/" className="text-xl font-bold">
                        PLST
                    </Link>
                    {isAuthenticated && (
                        <nav className="flex gap-4 text-sm">
                            <NavLink to="/" end className="hover:underline">
                                Dashboard
                            </NavLink>
                        </nav>
                    )}
                </div>

                {isAuthenticated ? (
                    <div className="flex items-center gap-3 text-sm">
                        <span>{user.email}</span>
                        <span className="rounded bg-slate-600 px-2 py-0.5 text-xs">
                            {user.role}
                        </span>
                        <button
                            onClick={handleLogout}
                            className="rounded bg-red-500 px-3 py-1 hover:bg-red-600"
                        >
                            Logout
                        </button>
                    </div>
                ) : (
                    <NavLink to="/login" className="text-sm hover:underline">
                        Log in
                    </NavLink>
                )}
            </div>
        </header>
    );
}
