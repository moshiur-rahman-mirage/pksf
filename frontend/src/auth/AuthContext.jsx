import {
    createContext,
    useContext,
    useState,
    useMemo,
    useCallback,
} from "react";

import {
    login as apiLogin,
    logout as apiLogout,
    decodeJwt,
} from "@/api/auth";

import { tokenStore } from "@/auth/tokenStore";

function userFromToken(token) {
    if (!token) return null;
    try {
        const decoded = decodeJwt(token);
        if (decoded.exp * 1000 <= Date.now()) return null;
        return { email: decoded.email, role: decoded.role };
    } catch {
        return null;
    }
}

const AuthContext = createContext(undefined);

export function AuthProvider({ children }) {
    const [user, setUser] = useState(() =>
        userFromToken(tokenStore.getAccessToken())
    );

    const login = useCallback(async (email, password) => {
        const tokens = await apiLogin(email, password);
        const nextUser = userFromToken(tokens.accessToken);
        setUser(nextUser);
        return nextUser;
    }, []);

    const logout = useCallback(async () => {
        try {
            await apiLogout();
        } finally {
            setUser(null);
        }
    }, []);

    const isAuthenticated = user !== null;

    const value = useMemo(
        () => ({ user, isAuthenticated, login, logout }),
        [user, isAuthenticated, login, logout]
    );

    return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
    const context = useContext(AuthContext);
    if (!context) {
        throw new Error("useAuth must be used within an AuthProvider");
    }
    return context;
}
