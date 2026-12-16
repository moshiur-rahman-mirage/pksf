
import client from "./client";
import { tokenStore } from "../auth/tokenStore";

export interface LoginResponse {
    accessToken: string;
    refreshToken: string;
}

export interface JwtPayload {
    sub: string;
    email: string;
    role: string;
    exp: number;
}

// LOGIN
export async function login(
    email: string,
    password: string
): Promise<LoginResponse> {

    const response = await client.post<LoginResponse>(
        "/auth/login",
        { email, password }
    );

    const tokens = response.data;

    tokenStore.setAccessToken(tokens.accessToken);
    tokenStore.setRefreshToken(tokens.refreshToken);

    return tokens;
}

// DECODE JWT
export function decodeJwt(token: string): JwtPayload {

    const parts = token.split(".");

    if (parts.length !== 3) {
        throw new Error("Invalid JWT format");
    }

    const payload = parts[1];

    const base64 = payload
        .replace(/-/g, "+")
        .replace(/_/g, "/");

    const paddedBase64 = base64.padEnd(
        base64.length + ((4 - base64.length % 4) % 4),
        "="
    );

    try {
        const decoded = atob(paddedBase64);
        const parsed = JSON.parse(decoded);

        return {
            sub: parsed.sub,
            email: parsed.email,
            role: parsed.role,
            exp: parsed.exp,
        };

    } catch {
        throw new Error("Unable to decode JWT payload");
    }
}

// REFRESH
export async function refresh(): Promise<LoginResponse> {

    const currentRefreshToken = tokenStore.getRefreshToken();

    const response = await client.post<LoginResponse>(
        "/auth/refresh",
        { refreshToken: currentRefreshToken }
    );

    const tokens = response.data;

    // Store rotated tokens
    tokenStore.setAccessToken(tokens.accessToken);
    tokenStore.setRefreshToken(tokens.refreshToken);

    return tokens;
}

// LOGOUT
export async function logout(): Promise<void> {

    try {
        await client.post("/auth/logout", {
            refreshToken: tokenStore.getRefreshToken(),
        });
    } finally {
        tokenStore.clear();
    }
}
