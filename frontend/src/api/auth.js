import client from "./client";
import { tokenStore } from "../auth/tokenStore";

export { refresh } from "./refresh";

// LOGIN -> { accessToken, refreshToken, tokenType, expiresIn }
export async function login(email, password) {
    const response = await client.post("/auth/login", { email, password });

    const tokens = response.data;
    tokenStore.setAccessToken(tokens.accessToken);
    tokenStore.setRefreshToken(tokens.refreshToken);

    return tokens;
}

// DECODE JWT (decoding is NOT verifying; the server verifies the signature)
// Returns { sub, email, role, exp }
export function decodeJwt(token) {
    const parts = token.split(".");

    if (parts.length !== 3) {
        throw new Error("Invalid JWT format");
    }

    // base64url -> base64, then restore padding
    const base64 = parts[1].replace(/-/g, "+").replace(/_/g, "/");
    const padded = base64.padEnd(
        base64.length + ((4 - (base64.length % 4)) % 4),
        "="
    );

    let parsed;
    try {
        // atob gives a binary string; TextDecoder makes UTF-8 claims safe
        const bytes = Uint8Array.from(atob(padded), (c) => c.charCodeAt(0));
        parsed = JSON.parse(new TextDecoder().decode(bytes));
    } catch {
        throw new Error("Unable to decode JWT payload");
    }

    const { sub, email, role, exp } = parsed;
    if (
        typeof sub !== "string" ||
        typeof email !== "string" ||
        typeof role !== "string" ||
        typeof exp !== "number"
    ) {
        throw new Error("JWT payload is missing required claims");
    }

    return { sub, email, role, exp };
}

// LOGOUT
export async function logout() {
    const currentRefreshToken = tokenStore.getRefreshToken();

    try {
        if (currentRefreshToken) {
            await client.post("/auth/logout", {
                refreshToken: currentRefreshToken,
            });
        }
    } finally {
        tokenStore.clear();
    }
}
