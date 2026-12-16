let accessToken = null;
let refreshToken = null;

export const tokenStore = {
    getAccessToken() {
        return accessToken;
    },
    setAccessToken(token) {
        accessToken = token;
    },
    getRefreshToken() {
        return refreshToken;
    },
    setRefreshToken(token) {
        refreshToken = token;
    },
    clear() {
        accessToken = null;
        refreshToken = null;
    },
};
