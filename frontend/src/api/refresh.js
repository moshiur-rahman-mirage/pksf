import axios from "axios";
import { tokenStore } from "@/auth/tokenStore";

// Plain axios (not `client`): skips our interceptors and keeps
// client.js <-> auth.js free of a circular import.
export async function refresh() {
    const currentRefreshToken = tokenStore.getRefreshToken();

    if (!currentRefreshToken) {
        throw new Error("No refresh token available");
    }

    const response = await axios.post(
        `${import.meta.env.VITE_API_URL}/auth/refresh`,
        { refreshToken: currentRefreshToken }
    );

    tokenStore.setAccessToken(response.data.accessToken);
    tokenStore.setRefreshToken(response.data.refreshToken);

    return response.data;
}
