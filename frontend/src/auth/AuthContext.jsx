import {
    createContext,
    useContext,
    useEffect,
    useState,
    useMemo,
    useCallback,
} from "react";

import {
    login as apiLogin,
    logout as apiLogout,
    decodeJwt,
    refresh,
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

// One restore attempt per page load. StrictMode runs effects twice in dev, and the
// backend ROTATES refresh tokens: a second refresh with the same token would fail.
// Sharing one promise means a single /auth/refresh call.
let restorePromise = null;

function restoreSession() {
    if (!restorePromise) {
        restorePromise = (async () => {
            if (!tokenStore.getRefreshToken()) return null;
            try {
                const tokens = await refresh(); // stores the new token pair
                return userFromToken(tokens.accessToken);
            } catch {
                tokenStore.clear(); // expired / revoked / garbage
                return null;
            }
        })();
    }
    return restorePromise;
}

const AuthContext = createContext(undefined);

export function AuthProvider({ children }) {
    const [user, setUser] = useState(() =>
        userFromToken(tokenStore.getAccessToken())
    );
    // true while we are asking the server to restore the session after a reload
    const [loading, setLoading] = useState(
        () => !user && Boolean(tokenStore.getRefreshToken())
    );

    useEffect(() => {
        let active = true;

        restoreSession().then((restored) => {
            if (!active) return;
            // don't overwrite a user who logged in while we were restoring
            if (restored) setUser((current) => current ?? restored);
            setLoading(false);
        });

        return () => {
            active = false;
        };
    }, []);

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
        () => ({ user, isAuthenticated, loading, login, logout }),
        [user, isAuthenticated, loading, login, logout]
    );

    return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth() {
    const context = useContext(AuthContext);
    if (!context) {
        throw new Error("useAuth must be used within an AuthProvider");
    }
    return context;
}
