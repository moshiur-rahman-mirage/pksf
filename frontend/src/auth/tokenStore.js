// Access token: memory only (a page reload drops it; we get a new one via refresh).
// Refresh token: sessionStorage, so it survives F5 but not closing the tab.
// Trade-off: any XSS can read sessionStorage. The real fix is an HttpOnly cookie
// set by the backend.
const REFRESH_KEY = "plst.refreshToken";

let accessToken = null;

function readRefresh() {
    try {
        return sessionStorage.getItem(REFRESH_KEY);
    } catch {
        return null; // storage blocked
    }
}

function writeRefresh(token) {
    try {
        if (token) sessionStorage.setItem(REFRESH_KEY, token);
        else sessionStorage.removeItem(REFRESH_KEY);
    } catch {
        // ignore: we simply won't survive a reload
    }
}

export const tokenStore = {
    getAccessToken() {
        return accessToken;
    },
    setAccessToken(token) {
        accessToken = token;
    },
    getRefreshToken() {
        return readRefresh();
    },
    setRefreshToken(token) {
        writeRefresh(token);
    },
    clear() {
        accessToken = null;
        writeRefresh(null);
    },
};
