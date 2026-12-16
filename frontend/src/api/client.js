import axios from "axios";

import { tokenStore } from "@/auth/tokenStore";
import { refresh } from "@/api/refresh";

const client = axios.create({
    baseURL: import.meta.env.VITE_API_URL,
});

// Shared refresh promise: parallel 401s trigger ONE refresh
let refreshPromise = null;

// REQUEST: attach the access token
client.interceptors.request.use(
    (config) => {
        const token = tokenStore.getAccessToken();
        if (token) {
            config.headers.set("Authorization", `Bearer ${token}`);
        }
        return config;
    },
    (error) => Promise.reject(error)
);

// RESPONSE: on 401 refresh once, then replay the request
client.interceptors.response.use(
    (response) => response,

    async (error) => {
        const originalRequest = error.config;

        if (error.response?.status !== 401 || !originalRequest) {
            return Promise.reject(error);
        }

        // Never refresh for the auth endpoints themselves
        const requestUrl = originalRequest.url ?? "";
        if (/(^|\/)auth(\/|$)/.test(requestUrl)) {
            return Promise.reject(error);
        }

        // Prevent infinite retry loops
        if (originalRequest._retry) {
            return Promise.reject(error);
        }
        originalRequest._retry = true;

        // Another request may already have refreshed the token
        const currentToken = tokenStore.getAccessToken();
        const sentAuthorization = originalRequest.headers.get("Authorization");

        if (
            currentToken &&
            sentAuthorization &&
            sentAuthorization !== `Bearer ${currentToken}`
        ) {
            originalRequest.headers.set("Authorization", `Bearer ${currentToken}`);
            return client(originalRequest);
        }

        try {
            if (!refreshPromise) {
                refreshPromise = refresh()
                    .then((tokens) => tokens.accessToken)
                    .catch((refreshError) => {
                        tokenStore.clear();
                        window.location.assign("/login");
                        throw refreshError;
                    })
                    .finally(() => {
                        refreshPromise = null;
                    });
            }

            const newAccessToken = await refreshPromise;

            originalRequest.headers.set(
                "Authorization",
                `Bearer ${newAccessToken}`
            );
            return client(originalRequest);
        } catch (refreshError) {
            return Promise.reject(refreshError);
        }
    }
);

export default client;
